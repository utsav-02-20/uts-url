package com.uts.urlshortener.controller;

import com.uts.urlshortener.entity.ShortUrl;
import com.uts.urlshortener.entity.User;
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
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = "app.analytics.enabled=false")
class RedirectIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ClickEventRepository clickEventRepository;

    @Autowired
    private ShortUrlRepository shortUrlRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private UserRepository userRepository;

    private User owner;

    @BeforeEach
    void setUp() {
        cleanDatabase();
        owner = userRepository.saveAndFlush(User.builder()
                .email("redirect-owner@example.com")
                .passwordHash("hashed")
                .fullName("Redirect Owner")
                .build());
    }

    @AfterEach
    void cleanDatabase() {
        clickEventRepository.deleteAll();
        shortUrlRepository.deleteAll();
        refreshTokenRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void shouldRedirectPubliclyWith302AndRespectCaseSensitivity() throws Exception {
        saveLink("CaseA1", "https://example.com/upper", true, false, Instant.now().plus(1, ChronoUnit.DAYS));
        saveLink("casea1", "https://example.com/lower", true, false, null);

        mockMvc.perform(get("/CaseA1"))
                .andExpect(status().isFound())
                .andExpect(header().string(HttpHeaders.LOCATION, "https://example.com/upper"))
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"));

        mockMvc.perform(get("/casea1"))
                .andExpect(status().isFound())
                .andExpect(header().string(HttpHeaders.LOCATION, "https://example.com/lower"))
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"));
    }

    @Test
    void shouldReturn404ForUnknownShortCodeWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/NoSuchCode"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("RESOURCE_NOT_FOUND"));
    }

    @Test
    void shouldReturn410ForExpiredDeactivatedDeletedAndUnsafeLinks() throws Exception {
        saveLink("expired1", "https://example.com/expired", true, false, Instant.now().minus(5, ChronoUnit.MINUTES));
        saveLink("deact01", "https://example.com/deactivated", false, false, null);
        saveLink("delet01", "https://example.com/deleted", true, true, null);
        saveLink("unsafe1", "javascript:alert(1)", true, false, null);

        mockMvc.perform(get("/expired1"))
                .andExpect(status().isGone())
                .andExpect(jsonPath("$.error.code").value("LINK_GONE"));

        mockMvc.perform(get("/deact01"))
                .andExpect(status().isGone())
                .andExpect(jsonPath("$.error.code").value("LINK_GONE"));

        mockMvc.perform(get("/delet01"))
                .andExpect(status().isGone())
                .andExpect(jsonPath("$.error.code").value("LINK_GONE"));

        mockMvc.perform(get("/unsafe1"))
                .andExpect(status().isGone())
                .andExpect(jsonPath("$.error.code").value("LINK_GONE"));
    }

    @Test
    void shouldNotInterfereWithProtectedManagementAndAuthApis() throws Exception {
        mockMvc.perform(get("/api/v1/urls"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));

        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
    }

    private void saveLink(String code, String url, boolean active, boolean deleted, Instant expiresAt) {
        shortUrlRepository.saveAndFlush(ShortUrl.builder()
                .shortCode(code)
                .originalUrl(url)
                .active(active)
                .deleted(deleted)
                .expiresAt(expiresAt)
                .user(owner)
                .build());
    }
}
