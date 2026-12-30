package com.uts.urlshortener.dto.cache;

import com.uts.urlshortener.entity.ShortUrl;

import java.time.Instant;

/**
 * Compact cache payload stored in Redis under a case-sensitive short-code key.
 * Supports both positive entries and short-lived negative (not-found) sentinels.
 */
public record UrlCacheEntry(
        Long id,
        String shortCode,
        String originalUrl,
        boolean active,
        boolean deleted,
        Instant expiresAt,
        boolean notFound
) {
    public static UrlCacheEntry fromEntity(ShortUrl shortUrl) {
        return new UrlCacheEntry(
                shortUrl.getId(),
                shortUrl.getShortCode(),
                shortUrl.getOriginalUrl(),
                shortUrl.isActive(),
                shortUrl.isDeleted(),
                shortUrl.getExpiresAt(),
                false
        );
    }

    public static UrlCacheEntry missing(String shortCode) {
        return new UrlCacheEntry(null, shortCode, null, false, false, null, true);
    }

    public boolean isExpiredAt(Instant now) {
        return expiresAt != null && !expiresAt.isAfter(now);
    }
}
