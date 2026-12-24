package com.uts.urlshortener.mapper;

import com.uts.urlshortener.dto.url.UrlResponse;
import com.uts.urlshortener.entity.ShortUrl;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UrlMapperTest {

    @Test
    void shouldBuildCanonicalShortUrlAndStripTrailingSlashes() {
        UrlMapper mapper = new UrlMapper("https://sho.rt///");
        Instant now = Instant.parse("2026-12-24T12:00:00Z");
        Instant expiry = now.plusSeconds(3600);

        ShortUrl entity = ShortUrl.builder()
                .id(42L)
                .shortCode("AbC1234")
                .originalUrl("https://example.com/page")
                .customAlias(true)
                .active(true)
                .expiresAt(expiry)
                .clickCount(5L)
                .createdAt(now)
                .build();

        UrlResponse response = mapper.toResponse(entity);

        assertThat(response.id()).isEqualTo(42L);
        assertThat(response.shortCode()).isEqualTo("AbC1234");
        assertThat(response.shortUrl()).isEqualTo("https://sho.rt/AbC1234");
        assertThat(response.originalUrl()).isEqualTo("https://example.com/page");
        assertThat(response.customAlias()).isTrue();
        assertThat(response.active()).isTrue();
        assertThat(response.expiresAt()).isEqualTo(expiry);
        assertThat(response.clickCount()).isEqualTo(5L);
        assertThat(response.createdAt()).isEqualTo(now);
    }

    @Test
    void shouldRejectBlankBaseUrl() {
        assertThatThrownBy(() -> new UrlMapper("   "))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
