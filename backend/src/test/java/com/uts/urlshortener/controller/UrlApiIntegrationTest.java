package com.uts.urlshortener.controller;

import com.uts.urlshortener.dto.auth.RegisterRequest;
import com.uts.urlshortener.dto.url.CreateUrlRequest;
import com.uts.urlshortener.entity.ShortUrl;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UrlApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ShortUrlRepository shortUrlRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private UserRepository userRepository;

    @BeforeEach
    @AfterEach
    void cleanDatabase() {
        shortUrlRepository.deleteAll();
        refreshTokenRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void shouldRejectUnauthenticatedUrlCreation() throws Exception {
        CreateUrlRequest request = new CreateUrlRequest("https://example.com", null, null);

        mockMvc.perform(post("/api/v1/urls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
    }

    @Test
    void shouldCreateShortUrlWithGeneratedCodeAndAssociateOwner() throws Exception {
        String token = registerAndGetAccessToken("creator@example.com");

        CreateUrlRequest request = new CreateUrlRequest("  HTTPS://EXAMPLE.COM/docs?ref=1  ", null, null);

        MvcResult result = mockMvc.perform(post("/api/v1/urls")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.originalUrl").value("https://example.com/docs?ref=1"))
                .andExpect(jsonPath("$.data.customAlias").value(false))
                .andExpect(jsonPath("$.data.active").value(true))
                .andExpect(jsonPath("$.data.clickCount").value(0))
                .andReturn();

        JsonNode data = objectMapper.readTree(result.getResponse().getContentAsString()).get("data");
        String shortCode = data.get("shortCode").asText();
        assertThat(shortCode).hasSize(7).matches("^[0-9a-zA-Z]{7}$");
        assertThat(data.get("shortUrl").asText()).isEqualTo("http://localhost:8080/" + shortCode);

        ShortUrl persisted = shortUrlRepository.findByShortCode(shortCode).orElseThrow();
        Long expectedOwnerId = userRepository.findByEmailIgnoreCase("creator@example.com").orElseThrow().getId();
        assertThat(persisted.getUser().getId()).isEqualTo(expectedOwnerId);
    }

    @Test
    void shouldSupportCaseSensitiveCustomAliasesExpirationAndRejectDuplicates() throws Exception {
        String token = registerAndGetAccessToken("alias@example.com");
        Instant expiresAt = Instant.now().plus(7, ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS);

        CreateUrlRequest upperReq = new CreateUrlRequest("https://example.com/upper", "MyLink", expiresAt);
        CreateUrlRequest lowerReq = new CreateUrlRequest("https://example.com/lower", "mylink", null);

        mockMvc.perform(post("/api/v1/urls")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(upperReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.shortCode").value("MyLink"))
                .andExpect(jsonPath("$.data.shortUrl").value("http://localhost:8080/MyLink"))
                .andExpect(jsonPath("$.data.customAlias").value(true))
                .andExpect(jsonPath("$.data.expiresAt").value(expiresAt.toString()));

        mockMvc.perform(post("/api/v1/urls")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(lowerReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.shortCode").value("mylink"));

        mockMvc.perform(post("/api/v1/urls")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateUrlRequest("https://example.com/dup", "MyLink", null))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("DUPLICATE_RESOURCE"));
    }

    @Test
    void shouldSupportIdempotencyKeyReplayConflictAndUserIsolation() throws Exception {
        String tokenA = registerAndGetAccessToken("idema@example.com");
        String tokenB = registerAndGetAccessToken("idemb@example.com");

        CreateUrlRequest firstReq = new CreateUrlRequest("https://example.com/idem", null, null);
        MvcResult createdResult = mockMvc.perform(post("/api/v1/urls")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA)
                        .header("Idempotency-Key", "req-key-123")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(firstReq)))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode firstData = objectMapper.readTree(createdResult.getResponse().getContentAsString()).get("data");
        long firstId = firstData.get("id").asLong();
        String firstCode = firstData.get("shortCode").asText();

        // Equivalent normalized URL with the same key replays the original record.
        CreateUrlRequest replayReq = new CreateUrlRequest("  HTTPS://EXAMPLE.COM/idem ", null, null);
        mockMvc.perform(post("/api/v1/urls")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA)
                        .header("Idempotency-Key", "req-key-123")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(replayReq)))
                .andExpect(status().isOk())
                .andExpect(header().string("Idempotent-Replay", "true"))
                .andExpect(jsonPath("$.data.id").value(firstId))
                .andExpect(jsonPath("$.data.shortCode").value(firstCode));

        // Different payload with the same key returns 409 Conflict.
        CreateUrlRequest conflictReq = new CreateUrlRequest("https://example.com/different", null, null);
        mockMvc.perform(post("/api/v1/urls")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA)
                        .header("Idempotency-Key", "req-key-123")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(conflictReq)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("DUPLICATE_RESOURCE"));

        // Another user can reuse the same Idempotency-Key independently.
        MvcResult userBResult = mockMvc.perform(post("/api/v1/urls")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenB)
                        .header("Idempotency-Key", "req-key-123")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(firstReq)))
                .andExpect(status().isCreated())
                .andReturn();

        long secondId = objectMapper.readTree(userBResult.getResponse().getContentAsString())
                .get("data").get("id").asLong();
        assertThat(secondId).isNotEqualTo(firstId);
        assertThat(shortUrlRepository.count()).isEqualTo(2);
    }

    @Test
    void shouldRejectInvalidUrlsReservedAliasesAndPastExpirations() throws Exception {
        String token = registerAndGetAccessToken("invalid@example.com");

        mockMvc.perform(post("/api/v1/urls")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateUrlRequest("javascript:alert(1)", null, null))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        mockMvc.perform(post("/api/v1/urls")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateUrlRequest("https://example.com", "admin", null))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        mockMvc.perform(post("/api/v1/urls")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateUrlRequest("http://localhost:8080/abc123", null, null))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        mockMvc.perform(post("/api/v1/urls")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateUrlRequest("https://example.com", null, Instant.now().minusSeconds(60)))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }

    private String registerAndGetAccessToken(String email) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RegisterRequest(email, "StrongPass123!", "Test User"))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString())
                .get("data").get("accessToken").asText();
    }
}
