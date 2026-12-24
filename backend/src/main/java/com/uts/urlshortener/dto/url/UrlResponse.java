package com.uts.urlshortener.dto.url;

import java.time.Instant;

/**
 * Response representation of a shortened URL.
 */
public record UrlResponse(
        Long id,
        String shortCode,
        String shortUrl,
        String originalUrl,
        boolean customAlias,
        boolean active,
        Instant expiresAt,
        long clickCount,
        Instant createdAt
) {
}
