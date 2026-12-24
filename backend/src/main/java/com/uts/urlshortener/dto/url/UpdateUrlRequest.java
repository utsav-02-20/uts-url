package com.uts.urlshortener.dto.url;

import java.time.Instant;

/**
 * Partial update payload for toggling link status or updating/clearing expiration.
 */
public record UpdateUrlRequest(
        Boolean active,
        Instant expiresAt,
        Boolean clearExpiration
) {
}
