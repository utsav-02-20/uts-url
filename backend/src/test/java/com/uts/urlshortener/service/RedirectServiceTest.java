package com.uts.urlshortener.service;

import com.uts.urlshortener.config.UrlProperties;
import com.uts.urlshortener.dto.cache.UrlCacheEntry;
import com.uts.urlshortener.dto.redirect.RedirectResult;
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
        UrlCacheEntry entry = new UrlCacheEntry(
                7L, "AbC1234", "https://example.com/target?x=1", true, false, future, false
        );

        when(urlLookupService.resolveShortCode("AbC1234")).thenReturn(Optional.of(entry));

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
        when(urlLookupService.resolveShortCode("missing1")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> redirectService.resolve("missing1"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void shouldThrowGoneForDeactivatedAndDeletedLinks() {
        UrlCacheEntry deactivated = new UrlCacheEntry(
                1L, "off123", "https://example.com", false, false, null, false
        );
        UrlCacheEntry deleted = new UrlCacheEntry(
                2L, "del123", "https://example.com", true, true, null, false
        );

        when(urlLookupService.resolveShortCode("off123")).thenReturn(Optional.of(deactivated));
        when(urlLookupService.resolveShortCode("del123")).thenReturn(Optional.of(deleted));

        assertThatThrownBy(() -> redirectService.resolve("off123"))
                .isInstanceOf(LinkGoneException.class);
        assertThatThrownBy(() -> redirectService.resolve("del123"))
                .isInstanceOf(LinkGoneException.class);
    }

    @Test
    void shouldThrowGoneWhenExpiredAtOrBeforeNow() {
        UrlCacheEntry exactExpiry = new UrlCacheEntry(
                3L, "expNow", "https://example.com", true, false, FIXED_NOW, false
        );
        UrlCacheEntry pastExpiry = new UrlCacheEntry(
                4L, "expOld", "https://example.com", true, false, FIXED_NOW.minusSeconds(1), false
        );

        when(urlLookupService.resolveShortCode("expNow")).thenReturn(Optional.of(exactExpiry));
        when(urlLookupService.resolveShortCode("expOld")).thenReturn(Optional.of(pastExpiry));

        assertThatThrownBy(() -> redirectService.resolve("expNow"))
                .isInstanceOf(LinkGoneException.class)
                .hasMessageContaining("expired");
        assertThatThrownBy(() -> redirectService.resolve("expOld"))
                .isInstanceOf(LinkGoneException.class)
                .hasMessageContaining("expired");
    }

    @Test
    void shouldBlockRedirectToUnverifiedOrUnsafeDestination() {
        UrlCacheEntry unsafeScheme = new UrlCacheEntry(
                5L, "badJs1", "javascript:alert(1)", true, false, null, false
        );
        UrlCacheEntry selfLoop = new UrlCacheEntry(
                6L, "loop01", "https://sho.rt/other", true, false, null, false
        );

        when(urlLookupService.resolveShortCode("badJs1")).thenReturn(Optional.of(unsafeScheme));
        when(urlLookupService.resolveShortCode("loop01")).thenReturn(Optional.of(selfLoop));

        assertThatThrownBy(() -> redirectService.resolve("badJs1"))
                .isInstanceOf(LinkGoneException.class);
        assertThatThrownBy(() -> redirectService.resolve("loop01"))
                .isInstanceOf(LinkGoneException.class);
    }
}
