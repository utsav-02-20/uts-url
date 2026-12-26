package com.uts.urlshortener.util;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ClickMetadataParserTest {

    @Test
    void shouldExtractAndNormalizeReferrerDomain() {
        assertThat(ClickMetadataParser.extractReferrerDomain("https://www.Google.com/search?q=url"))
                .isEqualTo("google.com");
        assertThat(ClickMetadataParser.extractReferrerDomain("https://news.ycombinator.com/item?id=1"))
                .isEqualTo("news.ycombinator.com");
        assertThat(ClickMetadataParser.extractReferrerDomain(null)).isEqualTo("Direct");
        assertThat(ClickMetadataParser.extractReferrerDomain("   ")).isEqualTo("Direct");
        assertThat(ClickMetadataParser.extractReferrerDomain("not a valid uri")).isEqualTo("Direct");
    }

    @Test
    void shouldParseBrowsersAndDeviceTypesAccurately() {
        String chromeDesktop = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/131.0 Safari/537.36";
        String edgeDesktop = "Mozilla/5.0 (Windows NT 10.0) AppleWebKit/537.36 Chrome/131.0 Safari/537.36 Edg/131.0";
        String firefoxMobile = "Mozilla/5.0 (Android 14; Mobile; rv:130.0) Gecko/130.0 Firefox/130.0";
        String ipadSafari = "Mozilla/5.0 (iPad; CPU OS 17_0 like Mac OS X) AppleWebKit/605.1.15 Version/17.0 Safari/604.1";
        String botAgent = "Googlebot/2.1 (+http://www.google.com/bot.html)";

        assertThat(ClickMetadataParser.parseBrowser(chromeDesktop)).isEqualTo("Chrome");
        assertThat(ClickMetadataParser.parseDeviceType(chromeDesktop)).isEqualTo("Desktop");

        assertThat(ClickMetadataParser.parseBrowser(edgeDesktop)).isEqualTo("Edge");
        assertThat(ClickMetadataParser.parseDeviceType(edgeDesktop)).isEqualTo("Desktop");

        assertThat(ClickMetadataParser.parseBrowser(firefoxMobile)).isEqualTo("Firefox");
        assertThat(ClickMetadataParser.parseDeviceType(firefoxMobile)).isEqualTo("Mobile");

        assertThat(ClickMetadataParser.parseBrowser(ipadSafari)).isEqualTo("Safari");
        assertThat(ClickMetadataParser.parseDeviceType(ipadSafari)).isEqualTo("Tablet");

        assertThat(ClickMetadataParser.parseBrowser(botAgent)).isEqualTo("Bot");
        assertThat(ClickMetadataParser.parseDeviceType(botAgent)).isEqualTo("Bot");

        assertThat(ClickMetadataParser.parseBrowser(null)).isEqualTo("Unknown");
        assertThat(ClickMetadataParser.parseDeviceType(null)).isEqualTo("Unknown");
    }

    @Test
    void shouldHashIpAddressesWithSaltAndNeverExposeRawIp() {
        String hashA = ClickMetadataParser.hashIpAddress("203.0.113.42", "salt-one");
        String hashB = ClickMetadataParser.hashIpAddress("203.0.113.42", "salt-one");
        String hashDifferentSalt = ClickMetadataParser.hashIpAddress("203.0.113.42", "salt-two");

        assertThat(hashA).hasSize(64).isEqualTo(hashB);
        assertThat(hashA).isNotEqualTo("203.0.113.42").doesNotContain("203.0.113.42");
        assertThat(hashA).isNotEqualTo(hashDifferentSalt);
        assertThat(ClickMetadataParser.hashIpAddress("   ", "salt-one")).isNull();
    }

    @Test
    void shouldStripControlCharactersAndTruncateLongValues() {
        assertThat(ClickMetadataParser.sanitizeReferrer("https://example.com\r\n/a")).isEqualTo("https://example.com/a");
        assertThat(ClickMetadataParser.sanitizeUserAgent("A".repeat(700))).hasSize(512);
    }
}
