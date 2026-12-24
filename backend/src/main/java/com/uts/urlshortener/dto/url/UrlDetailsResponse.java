package com.uts.urlshortener.dto.url;

import java.time.Instant;

/**
 * Detailed representation of a shortened URL for management views.
 */
public record UrlDetailsResponse(
        Long id,
        String shortCode,
        String shortUrl,
        String originalUrl,
        boolean customAlias,
        boolean active,
        boolean expired,
        Instant expiresAt,
        long clickCount,
        Instant createdAt,
        Instant updatedAt
) {
}
