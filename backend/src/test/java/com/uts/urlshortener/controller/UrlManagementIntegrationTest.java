package com.uts.urlshortener.controller;

import com.uts.urlshortener.dto.auth.RegisterRequest;
import com.uts.urlshortener.dto.url.CreateUrlRequest;
import com.uts.urlshortener.dto.url.UpdateUrlRequest;
import com.uts.urlshortener.entity.ShortUrl;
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
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = "app.analytics.enabled=false")
class UrlManagementIntegrationTest {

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
    void shouldRejectUnauthenticatedRequestsToAllManagementEndpoints() throws Exception {
        mockMvc.perform(get("/api/v1/urls")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/urls/1")).andExpect(status().isUnauthorized());
        mockMvc.perform(patch("/api/v1/urls/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateUrlRequest(false, null, null))))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/api/v1/urls/1")).andExpect(status().isUnauthorized());
    }

    @Test
    void shouldListPaginateSearchFilterAndSortOnlyOwnedUrls() throws Exception {
        String tokenA = registerAndGetToken("mgmta@example.com");
        String tokenB = registerAndGetToken("mgmtb@example.com");

        long id1 = createLinkAndGetId(tokenA, "https://docs.example.com/java", "javaDoc");
        long id2 = createLinkAndGetId(tokenA, "https://blog.example.com/spring", "springBlog");
        long id3 = createLinkAndGetId(tokenA, "https://shop.example.com/100%25deal", "promoDeal");
        createLinkAndGetId(tokenB, "https://docs.example.com/secret-b", "secretB");

        // Bump click counts directly to verify sorting by clickCount.
        setClickCount(id1, 5);
        setClickCount(id2, 20);
        setClickCount(id3, 12);

        // Deactivate id2 to verify active filter.
        mockMvc.perform(patch("/api/v1/urls/" + id2)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateUrlRequest(false, null, null))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.active").value(false));

        // Sorted descending by clickCount, page size 2.
        mockMvc.perform(get("/api/v1/urls")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA)
                        .param("page", "0")
                        .param("size", "2")
                        .param("sortBy", "clickCount")
                        .param("sortDir", "desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(3))
                .andExpect(jsonPath("$.data.totalPages").value(2))
                .andExpect(jsonPath("$.data.first").value(true))
                .andExpect(jsonPath("$.data.last").value(false))
                .andExpect(jsonPath("$.data.content[0].shortCode").value("springBlog"))
                .andExpect(jsonPath("$.data.content[1].shortCode").value("promoDeal"));

        // Search case-insensitively across URL/code without leaking User B's link.
        mockMvc.perform(get("/api/v1/urls")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA)
                        .param("search", "DOCS.EXAMPLE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].shortCode").value("javaDoc"));

        // Filter active links only.
        mockMvc.perform(get("/api/v1/urls")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA)
                        .param("active", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(2));

        // Literal wildcard character search does not match everything.
        mockMvc.perform(get("/api/v1/urls")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA)
                        .param("search", "100%25"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].shortCode").value("promoDeal"));

        // Invalid sortBy field rejected.
        mockMvc.perform(get("/api/v1/urls")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA)
                        .param("sortBy", "invalidField"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }

    @Test
    void shouldUpdateExpirationToggleStatusAndEnforceOwnership() throws Exception {
        String tokenA = registerAndGetToken("ownera@example.com");
        String tokenB = registerAndGetToken("ownerb@example.com");

        long linkId = createLinkAndGetId(tokenA, "https://example.com/managed", "manageMe");
        Instant futureExpiry = Instant.now().plus(14, ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS);

        // Owner can view details.
        mockMvc.perform(get("/api/v1/urls/" + linkId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.shortCode").value("manageMe"))
                .andExpect(jsonPath("$.data.expired").value(false));

        // User B cannot view, update, or delete User A's link.
        mockMvc.perform(get("/api/v1/urls/" + linkId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenB))
                .andExpect(status().isNotFound());
        mockMvc.perform(patch("/api/v1/urls/" + linkId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateUrlRequest(false, null, null))))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/v1/urls/" + linkId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        // Set expiration and deactivate -> redirect returns 410 Gone.
        mockMvc.perform(patch("/api/v1/urls/" + linkId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateUrlRequest(false, futureExpiry, null))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.active").value(false))
                .andExpect(jsonPath("$.data.expiresAt").value(futureExpiry.toString()));

        mockMvc.perform(get("/manageMe")).andExpect(status().isGone());

        // Restore link and clear expiration -> redirect works again with 302 Found.
        mockMvc.perform(patch("/api/v1/urls/" + linkId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateUrlRequest(true, null, true))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.active").value(true))
                .andExpect(jsonPath("$.data.expiresAt").doesNotExist());

        mockMvc.perform(get("/manageMe")).andExpect(status().isFound());

        // Past expiration rejected.
        mockMvc.perform(patch("/api/v1/urls/" + linkId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UpdateUrlRequest(null, Instant.now().minusSeconds(60), null))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }

    @Test
    void shouldSoftDeletePreserveHistoryAndPreventShortCodeReuse() throws Exception {
        String token = registerAndGetToken("delete@example.com");
        long linkId = createLinkAndGetId(token, "https://example.com/old", "retireMe");

        mockMvc.perform(delete("/api/v1/urls/" + linkId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        // Record remains in database with soft-delete metadata.
        ShortUrl persisted = shortUrlRepository.findById(linkId).orElseThrow();
        assertThat(persisted.isDeleted()).isTrue();
        assertThat(persisted.isActive()).isFalse();
        assertThat(persisted.getDeletedAt()).isNotNull();

        // Hidden from list and details, gone on redirect.
        mockMvc.perform(get("/api/v1/urls")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(0));

        mockMvc.perform(get("/api/v1/urls/" + linkId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/retireMe")).andExpect(status().isGone());

        // Soft-deleted short code cannot be reused.
        mockMvc.perform(post("/api/v1/urls")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateUrlRequest("https://example.com/new", "retireMe", null))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("DUPLICATE_RESOURCE"));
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

    private void setClickCount(long id, long count) {
        ShortUrl link = shortUrlRepository.findById(id).orElseThrow();
        link.setClickCount(count);
        shortUrlRepository.saveAndFlush(link);
    }
}
