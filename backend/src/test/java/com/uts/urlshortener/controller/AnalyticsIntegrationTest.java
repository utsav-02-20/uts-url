package com.uts.urlshortener.controller;

import com.uts.urlshortener.dto.auth.RegisterRequest;
import com.uts.urlshortener.dto.url.CreateUrlRequest;
import com.uts.urlshortener.entity.ClickEvent;
import com.uts.urlshortener.repository.ClickEventRepository;
import com.uts.urlshortener.repository.RefreshTokenRepository;
import com.uts.urlshortener.repository.ShortUrlRepository;
import com.uts.urlshortener.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AnalyticsIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ClickEventRepository clickEventRepository;

    @Autowired
    private ShortUrlRepository shortUrlRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private UserRepository userRepository;

    @BeforeEach
    @AfterEach
    void cleanDatabase() {
        clickEventRepository.deleteAll();
        shortUrlRepository.deleteAll();
        refreshTokenRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void shouldRejectUnauthenticatedAnalyticsRequests() throws Exception {
        mockMvc.perform(get("/api/v1/urls/1/analytics"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
    }

    @Test
    void shouldCaptureRedirectEventsAsynchronouslyHashIpsAndServeOwnerOnlyAnalytics() throws Exception {
        String tokenA = registerAndGetToken("analyticsa@example.com");
        String tokenB = registerAndGetToken("analyticsb@example.com");
        long urlId = createLinkAndGetId(tokenA, "https://example.com/landing", "trackMe");

        // Click 1: Chrome desktop from Google.
        mockMvc.perform(get("/trackMe")
                        .header(HttpHeaders.REFERER, "https://www.google.com/search?q=uts")
                        .header(HttpHeaders.USER_AGENT, "Mozilla/5.0 (Windows NT 10.0) Chrome/131.0 Safari/537.36"))
                .andExpect(status().isFound());

        // Click 2: Firefox mobile direct visit.
        mockMvc.perform(get("/trackMe")
                        .header(HttpHeaders.USER_AGENT, "Mozilla/5.0 (Android 14; Mobile; rv:130.0) Firefox/130.0"))
                .andExpect(status().isFound());

        // Unknown short code must not record analytics.
        mockMvc.perform(get("/doesNotExist99")).andExpect(status().isNotFound());

        // Wait for async bounded executor to persist both click events.
        awaitClickCount(urlId, 2);

        List<ClickEvent> events = clickEventRepository.findAll();
        assertThat(events).hasSize(2);
        assertThat(events).allSatisfy(event -> {
            assertThat(event.getIpHash()).isNotBlank().hasSize(64);
            assertThat(event.getIpHash()).doesNotContain("127.0.0.1");
        });

        // Owner receives aggregated analytics.
        Instant from = Instant.now().minus(2, ChronoUnit.DAYS);
        Instant to = Instant.now().plus(1, ChronoUnit.DAYS);
        mockMvc.perform(get("/api/v1/urls/" + urlId + "/analytics")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA)
                        .param("from", from.toString())
                        .param("to", to.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.urlId").value(urlId))
                .andExpect(jsonPath("$.data.shortCode").value("trackMe"))
                .andExpect(jsonPath("$.data.totalClicks").value(2))
                .andExpect(jsonPath("$.data.rangeClicks").value(2))
                .andExpect(jsonPath("$.data.clicksOverTime").isArray())
                .andExpect(jsonPath("$.data.topReferrers.length()").value(2))
                .andExpect(jsonPath("$.data.browsers.length()").value(2))
                .andExpect(jsonPath("$.data.devices.length()").value(2));

        // Another user cannot view analytics for User A's URL.
        mockMvc.perform(get("/api/v1/urls/" + urlId + "/analytics")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        // Invalid date ranges rejected.
        mockMvc.perform(get("/api/v1/urls/" + urlId + "/analytics")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA)
                        .param("from", to.toString())
                        .param("to", from.toString()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        mockMvc.perform(get("/api/v1/urls/" + urlId + "/analytics")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA)
                        .param("from", Instant.now().minus(400, ChronoUnit.DAYS).toString())
                        .param("to", Instant.now().toString()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }

    private void awaitClickCount(long urlId, long expected) throws InterruptedException {
        long deadline = System.currentTimeMillis() + 5000;
        while (System.currentTimeMillis() < deadline) {
            long current = shortUrlRepository.findById(urlId).orElseThrow().getClickCount();
            if (current >= expected && clickEventRepository.count() >= expected) {
                return;
            }
            Thread.sleep(50);
        }
        assertThat(clickEventRepository.count()).isEqualTo(expected);
        assertThat(shortUrlRepository.findById(urlId).orElseThrow().getClickCount()).isEqualTo(expected);
    }

    private String registerAndGetToken(String email) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RegisterRequest(email, "StrongPass123!", "Test User"))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString())
                .get("data").get("accessToken").asText();
    }

    private long createLinkAndGetId(String token, String url, String alias) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/urls")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateUrlRequest(url, alias, null))))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode data = objectMapper.readTree(result.getResponse().getContentAsString()).get("data");
        return data.get("id").asLong();
    }
}
