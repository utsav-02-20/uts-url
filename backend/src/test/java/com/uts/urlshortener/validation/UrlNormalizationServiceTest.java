package com.uts.urlshortener.validation;

import com.uts.urlshortener.exception.ValidationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UrlNormalizationServiceTest {

    private final UrlNormalizationService service = new UrlNormalizationService();

    @Test
    void shouldTrimAndLowercaseSchemeAndHostAndNormalizeEmptyPath() {
        assertThat(service.normalizeUrl("  HTTPS://EXAMPLE.COM  "))
                .isEqualTo("https://example.com/");
    }

    @Test
    void shouldRemoveDefaultPortsAndKeepCustomPorts() {
        assertThat(service.normalizeUrl("http://Example.COM:80/docs"))
                .isEqualTo("http://example.com/docs");
        assertThat(service.normalizeUrl("https://Example.COM:443/docs"))
                .isEqualTo("https://example.com/docs");
        assertThat(service.normalizeUrl("https://Example.COM:8443/docs"))
                .isEqualTo("https://example.com:8443/docs");
    }

    @Test
    void shouldPreservePathCasePercentEncodingQueryAndFragment() {
        String raw = "HTTPS://Example.COM/My%20Path/CaseSensitive?a=1&b=two%20three#Section-1";
        assertThat(service.normalizeUrl(raw))
                .isEqualTo("https://example.com/My%20Path/CaseSensitive?a=1&b=two%20three#Section-1");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            "   ",
            "https://example.com/has space",
            "https://example.com/\r\ninjected",
            "https://example.com/\tpath",
            "http://[::1"
    })
    void shouldRejectBlankControlWhitespaceAndMalformedUrls(String rawUrl) {
        assertThatThrownBy(() -> service.normalizeUrl(rawUrl))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void shouldTrimAliasWhilePreservingCaseAndMapBlankToNull() {
        assertThat(service.normalizeAlias(null)).isNull();
        assertThat(service.normalizeAlias("   ")).isNull();
        assertThat(service.normalizeAlias("  MyAlias_9  ")).isEqualTo("MyAlias_9");
    }
}
