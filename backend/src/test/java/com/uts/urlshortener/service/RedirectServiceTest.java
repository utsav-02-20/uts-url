package com.uts.urlshortener.service;

import com.uts.urlshortener.config.UrlProperties;
import com.uts.urlshortener.dto.redirect.RedirectResult;
import com.uts.urlshortener.entity.ShortUrl;
import com.uts.urlshortener.exception.LinkGoneException;
import com.uts.urlshortener.exception.ResourceNotFoundException;
import com.uts.urlshortener.validation.ReservedAliasValidator;
import com.uts.urlshortener.validation.UrlNormalizationService;
import com.uts.urlshortener.validation.UrlValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.net.URI;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RedirectServiceTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-12-24T12:00:00Z");

    @Mock
    private UrlLookupService urlLookupService;

    private RedirectService redirectService;

    @BeforeEach
    void setUp() {
        UrlProperties properties = new UrlProperties();
        Clock fixedClock = Clock.fixed(FIXED_NOW, ZoneOffset.UTC);
        UrlValidator urlValidator = new UrlValidator(
                new UrlNormalizationService(),
                new ReservedAliasValidator(properties),
                properties,
                "https://sho.rt",
                fixedClock
        );
        redirectService = new RedirectService(urlLookupService, urlValidator, fixedClock);
    }

    @Test
    void shouldResolveActiveNonExpiredShortUrl() {
        Instant future = FIXED_NOW.plusSeconds(3600);
        ShortUrl link = ShortUrl.builder()
                .id(7L)
                .shortCode("AbC1234")
                .originalUrl("https://example.com/target?x=1")
                .active(true)
                .deleted(false)
                .expiresAt(future)
                .build();

        when(urlLookupService.findByShortCode("AbC1234")).thenReturn(Optional.of(link));

        RedirectResult result = redirectService.resolve("AbC1234");

        assertThat(result.shortUrlId()).isEqualTo(7L);
        assertThat(result.shortCode()).isEqualTo("AbC1234");
        assertThat(result.targetUri()).isEqualTo(URI.create("https://example.com/target?x=1"));
        assertThat(result.expiresAt()).isEqualTo(future);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "bad.code", "has space", "a/b"})
    void shouldRejectInvalidShortCodeFormatsWithoutLookup(String invalidCode) {
        assertThatThrownBy(() -> redirectService.resolve(invalidCode))
                .isInstanceOf(ResourceNotFoundException.class);
        verifyNoInteractions(urlLookupService);
    }

    @Test
    void shouldThrowNotFoundForUnknownShortCode() {
        when(urlLookupService.findByShortCode("missing1")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> redirectService.resolve("missing1"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void shouldThrowGoneForDeactivatedAndDeletedLinks() {
        ShortUrl deactivated = ShortUrl.builder()
                .shortCode("off123")
                .originalUrl("https://example.com")
                .active(false)
                .deleted(false)
                .build();
        ShortUrl deleted = ShortUrl.builder()
                .shortCode("del123")
                .originalUrl("https://example.com")
                .active(true)
                .deleted(true)
                .build();

        when(urlLookupService.findByShortCode("off123")).thenReturn(Optional.of(deactivated));
        when(urlLookupService.findByShortCode("del123")).thenReturn(Optional.of(deleted));

        assertThatThrownBy(() -> redirectService.resolve("off123"))
                .isInstanceOf(LinkGoneException.class);
        assertThatThrownBy(() -> redirectService.resolve("del123"))
                .isInstanceOf(LinkGoneException.class);
    }

    @Test
    void shouldThrowGoneWhenExpiredAtOrBeforeNow() {
        ShortUrl exactExpiry = ShortUrl.builder()
                .shortCode("expNow")
                .originalUrl("https://example.com")
                .active(true)
                .expiresAt(FIXED_NOW)
                .build();
        ShortUrl pastExpiry = ShortUrl.builder()
                .shortCode("expOld")
                .originalUrl("https://example.com")
                .active(true)
                .expiresAt(FIXED_NOW.minusSeconds(1))
                .build();

        when(urlLookupService.findByShortCode("expNow")).thenReturn(Optional.of(exactExpiry));
        when(urlLookupService.findByShortCode("expOld")).thenReturn(Optional.of(pastExpiry));

        assertThatThrownBy(() -> redirectService.resolve("expNow"))
                .isInstanceOf(LinkGoneException.class)
                .hasMessageContaining("expired");
        assertThatThrownBy(() -> redirectService.resolve("expOld"))
                .isInstanceOf(LinkGoneException.class)
                .hasMessageContaining("expired");
    }

    @Test
    void shouldBlockRedirectToUnverifiedOrUnsafeDestination() {
        ShortUrl unsafeScheme = ShortUrl.builder()
                .shortCode("badJs1")
                .originalUrl("javascript:alert(1)")
                .active(true)
                .build();
        ShortUrl selfLoop = ShortUrl.builder()
                .shortCode("loop01")
                .originalUrl("https://sho.rt/other")
                .active(true)
                .build();

        when(urlLookupService.findByShortCode("badJs1")).thenReturn(Optional.of(unsafeScheme));
        when(urlLookupService.findByShortCode("loop01")).thenReturn(Optional.of(selfLoop));

        assertThatThrownBy(() -> redirectService.resolve("badJs1"))
                .isInstanceOf(LinkGoneException.class);
        assertThatThrownBy(() -> redirectService.resolve("loop01"))
                .isInstanceOf(LinkGoneException.class);
    }
}
