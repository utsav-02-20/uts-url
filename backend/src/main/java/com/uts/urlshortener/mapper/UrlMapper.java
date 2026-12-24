package com.uts.urlshortener.mapper;

import com.uts.urlshortener.dto.url.UrlDetailsResponse;
import com.uts.urlshortener.dto.url.UrlResponse;
import com.uts.urlshortener.entity.ShortUrl;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Maps {@link ShortUrl} entities to API response DTOs with canonical short URLs.
 */
@Component
public class UrlMapper {

    private final String normalizedBaseUrl;

    public UrlMapper(@Value("${app.base-url:http://localhost:8080}") String appBaseUrl) {
        if (appBaseUrl == null || appBaseUrl.isBlank()) {
            throw new IllegalArgumentException("app.base-url must not be blank");
        }
        String trimmed = appBaseUrl.trim();
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        this.normalizedBaseUrl = trimmed;
    }

    public UrlResponse toResponse(ShortUrl shortUrl) {
        return new UrlResponse(
                shortUrl.getId(),
                shortUrl.getShortCode(),
                buildCanonicalShortUrl(shortUrl.getShortCode()),
                shortUrl.getOriginalUrl(),
                shortUrl.isCustomAlias(),
                shortUrl.isActive(),
                shortUrl.getExpiresAt(),
                shortUrl.getClickCount(),
                shortUrl.getCreatedAt()
        );
    }

    public UrlDetailsResponse toDetailsResponse(ShortUrl shortUrl, Instant now) {
        boolean expired = shortUrl.getExpiresAt() != null && !shortUrl.getExpiresAt().isAfter(now);
        return new UrlDetailsResponse(
                shortUrl.getId(),
                shortUrl.getShortCode(),
                buildCanonicalShortUrl(shortUrl.getShortCode()),
                shortUrl.getOriginalUrl(),
                shortUrl.isCustomAlias(),
                shortUrl.isActive(),
                expired,
                shortUrl.getExpiresAt(),
                shortUrl.getClickCount(),
                shortUrl.getCreatedAt(),
                shortUrl.getUpdatedAt()
        );
    }

    public String buildCanonicalShortUrl(String shortCode) {
        return normalizedBaseUrl + "/" + shortCode;
    }
}
