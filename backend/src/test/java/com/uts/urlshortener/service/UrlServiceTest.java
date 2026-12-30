package com.uts.urlshortener.service;

import com.uts.urlshortener.dto.url.CreateUrlRequest;
import com.uts.urlshortener.entity.ShortUrl;
import com.uts.urlshortener.entity.User;
import com.uts.urlshortener.exception.DuplicateResourceException;
import com.uts.urlshortener.exception.ResourceNotFoundException;
import com.uts.urlshortener.exception.ValidationException;
import com.uts.urlshortener.mapper.UrlMapper;
import com.uts.urlshortener.repository.ShortUrlRepository;
import com.uts.urlshortener.repository.UserRepository;
import com.uts.urlshortener.service.UrlService.CreatedUrl;
import com.uts.urlshortener.util.TokenHashUtil;
import com.uts.urlshortener.validation.UrlValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.Instant;
import java.util.Optional;
import java.util.function.Function;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UrlServiceTest {

    @Mock
    private UrlValidator urlValidator;
    @Mock
    private CodeGeneratorService codeGeneratorService;
    @Mock
    private UrlPersistenceService urlPersistenceService;
    @Mock
    private ShortUrlRepository shortUrlRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private CacheService cacheService;

    private UrlService urlService;

    @BeforeEach
    void setUp() {
        urlService = new UrlService(
                urlValidator,
                codeGeneratorService,
                urlPersistenceService,
                shortUrlRepository,
                userRepository,
                new UrlMapper("http://localhost:8080"),
                cacheService
        );
    }

    @Test
    void shouldReplayExistingShortUrlWhenIdempotencyKeyAndPayloadMatch() {
        Instant expiresAt = Instant.parse("2027-01-01T00:00:00Z");
        CreateUrlRequest request = new CreateUrlRequest("https://EXAMPLE.COM", "my-link", expiresAt);
        String expectedHash = TokenHashUtil.sha256Hex("https://example.com/\nmy-link\n" + expiresAt);

        ShortUrl existing = ShortUrl.builder()
                .id(10L)
                .shortCode("my-link")
                .originalUrl("https://example.com/")
                .customAlias(true)
                .active(true)
                .expiresAt(expiresAt)
                .idempotencyKey("idem-1")
                .idempotencyRequestHash(expectedHash)
                .build();

        when(urlValidator.validateAndNormalizeUrl("https://EXAMPLE.COM")).thenReturn("https://example.com/");
        when(urlValidator.validateCustomAlias("my-link")).thenReturn("my-link");
        when(urlValidator.validateExpiration(expiresAt)).thenReturn(expiresAt);
        when(shortUrlRepository.findByUserIdAndIdempotencyKey(1L, "idem-1")).thenReturn(Optional.of(existing));

        CreatedUrl result = urlService.createShortUrl(request, 1L, "  idem-1  ");

        assertThat(result.replayed()).isTrue();
        assertThat(result.response().shortUrl()).isEqualTo("http://localhost:8080/my-link");
        verifyNoInteractions(codeGeneratorService, urlPersistenceService, userRepository);
    }

    @Test
    void shouldRejectIdempotencyKeyReusedWithDifferentPayload() {
        CreateUrlRequest request = new CreateUrlRequest("https://other.com", null, null);
        ShortUrl existing = ShortUrl.builder()
                .id(10L)
                .shortCode("AbC1234")
                .originalUrl("https://example.com/")
                .idempotencyKey("idem-1")
                .idempotencyRequestHash("different-hash")
                .build();

        when(urlValidator.validateAndNormalizeUrl("https://other.com")).thenReturn("https://other.com/");
        when(urlValidator.validateCustomAlias(null)).thenReturn(null);
        when(urlValidator.validateExpiration(null)).thenReturn(null);
        when(shortUrlRepository.findByUserIdAndIdempotencyKey(1L, "idem-1")).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> urlService.createShortUrl(request, 1L, "idem-1"))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("different request payload");
    }

    @Test
    void shouldRejectInvalidIdempotencyKey() {
        CreateUrlRequest request = new CreateUrlRequest("https://example.com", null, null);
        when(urlValidator.validateAndNormalizeUrl(any())).thenReturn("https://example.com/");

        assertThatThrownBy(() -> urlService.createShortUrl(request, 1L, "a".repeat(129)))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> urlService.createShortUrl(request, 1L, "bad key"))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void shouldThrowWhenAuthenticatedUserIsMissing() {
        CreateUrlRequest request = new CreateUrlRequest("https://example.com", null, null);
        when(urlValidator.validateAndNormalizeUrl(any())).thenReturn("https://example.com/");
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> urlService.createShortUrl(request, 99L, null))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @SuppressWarnings("unchecked")
    void shouldRecoverConcurrentIdempotencyRaceAsReplay() {
        CreateUrlRequest request = new CreateUrlRequest("https://example.com", null, null);
        String expectedHash = TokenHashUtil.sha256Hex("https://example.com/\n\n");
        User owner = User.builder().id(1L).build();
        ShortUrl winner = ShortUrl.builder()
                .id(11L)
                .shortCode("WinCode")
                .originalUrl("https://example.com/")
                .active(true)
                .idempotencyKey("race-key")
                .idempotencyRequestHash(expectedHash)
                .build();

        when(urlValidator.validateAndNormalizeUrl("https://example.com")).thenReturn("https://example.com/");
        when(urlValidator.validateCustomAlias(null)).thenReturn(null);
        when(urlValidator.validateExpiration(null)).thenReturn(null);
        when(shortUrlRepository.findByUserIdAndIdempotencyKey(1L, "race-key"))
                .thenReturn(Optional.empty(), Optional.of(winner));
        when(userRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(codeGeneratorService.executeWithUniqueCode(eq(null), any(Function.class)))
                .thenThrow(new DataIntegrityViolationException("uk_short_urls_user_idempotency"));

        CreatedUrl result = urlService.createShortUrl(request, 1L, "race-key");

        assertThat(result.replayed()).isTrue();
        assertThat(result.response().shortCode()).isEqualTo("WinCode");
    }
}
