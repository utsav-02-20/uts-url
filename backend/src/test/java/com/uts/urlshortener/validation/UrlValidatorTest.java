package com.uts.urlshortener.validation;

import com.uts.urlshortener.config.UrlProperties;
import com.uts.urlshortener.exception.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UrlValidatorTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-12-24T12:00:00Z");

    private UrlProperties properties;
    private UrlValidator validator;

    @BeforeEach
    void setUp() {
        properties = new UrlProperties();
        properties.setMaxExpiration(Duration.ofDays(365));
        validator = new UrlValidator(
                new UrlNormalizationService(),
                new ReservedAliasValidator(properties),
                properties,
                "https://sho.rt",
                Clock.fixed(FIXED_NOW, ZoneOffset.UTC)
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "https://example.com",
            "http://sub.example.com/path?a=1#top",
            "https://example.com:8443/a%20b",
            "http://localhost:3000/callback",
            "http://127.0.0.1:9000/health",
            "http://[::1]:8080/test"
    })
    void shouldAcceptValidHttpAndHttpsUrls(String rawUrl) {
        assertThat(validator.validateAndNormalizeUrl(rawUrl)).isNotBlank();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "javascript:alert(1)",
            "data:text/html,<script>alert(1)</script>",
            "file:///etc/passwd",
            "ftp://example.com/file.txt",
            "mailto:user@example.com",
            "vbscript:msgbox(1)",
            "/relative/path",
            "example.com",
            "https://",
            "https://user:pass@example.com/path",
            "https://example..com/path",
            "https://foo_bar.com/path",
            "https://intranet/dashboard",
            "https://example.123/path"
    })
    void shouldRejectInvalidSchemesMalformedUrlsAndCredentials(String rawUrl) {
        assertThatThrownBy(() -> validator.validateAndNormalizeUrl(rawUrl))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void shouldRejectUrlsExceedingMaximumLength() {
        String longUrl = "https://example.com/" + "a".repeat(2040);
        assertThatThrownBy(() -> validator.validateAndNormalizeUrl(longUrl))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("2048");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "https://sho.rt/abc123",
            "http://SHO.RT/abc123",
            "https://sho.rt:443/custom",
            "http://sho.rt:80/custom"
    })
    void shouldRejectShorteningOwnApplicationUrls(String rawUrl) {
        assertThatThrownBy(() -> validator.validateAndNormalizeUrl(rawUrl))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("own URLs");
    }

    @Test
    void shouldMatchPortAndBasePathForSelfShorteningCheck() {
        UrlValidator localValidator = new UrlValidator(
                new UrlNormalizationService(),
                new ReservedAliasValidator(properties),
                properties,
                "http://localhost:8080/s",
                Clock.fixed(FIXED_NOW, ZoneOffset.UTC)
        );

        assertThatThrownBy(() -> localValidator.validateAndNormalizeUrl("http://localhost:8080/s/AbC123"))
                .isInstanceOf(ValidationException.class);
        assertThat(localValidator.validateAndNormalizeUrl("http://localhost:8080/docs"))
                .isEqualTo("http://localhost:8080/docs");
        assertThat(localValidator.validateAndNormalizeUrl("http://localhost:3000/s/AbC123"))
                .isEqualTo("http://localhost:3000/s/AbC123");
    }

    @Test
    void shouldValidateCustomAliasesAndPreserveCase() {
        assertThat(validator.validateCustomAlias(null)).isNull();
        assertThat(validator.validateCustomAlias("   ")).isNull();
        assertThat(validator.validateCustomAlias("  My_Link-2026  ")).isEqualTo("My_Link-2026");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "ab",
            "a12345678901234567890123456789012",
            "-leading",
            "trailing-",
            "_leading",
            "trailing_",
            "has space",
            "has/slash",
            "has.dot",
            "bad@alias",
            "admin",
            "API"
    })
    void shouldRejectInvalidOrReservedCustomAliases(String alias) {
        assertThatThrownBy(() -> validator.validateCustomAlias(alias))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void shouldValidateExpirationTimestamp() {
        assertThat(validator.validateExpiration(null)).isNull();

        Instant validFuture = FIXED_NOW.plus(Duration.ofDays(30));
        assertThat(validator.validateExpiration(validFuture)).isEqualTo(validFuture);

        assertThatThrownBy(() -> validator.validateExpiration(FIXED_NOW))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> validator.validateExpiration(FIXED_NOW.minusSeconds(1)))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> validator.validateExpiration(FIXED_NOW.plus(Duration.ofDays(366))))
                .isInstanceOf(ValidationException.class);
    }
}
