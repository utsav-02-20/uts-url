package com.uts.urlshortener.dto.redirect;

import java.net.URI;
import java.time.Instant;

/**
 * Resolved redirect target produced after validating link existence, status,
 * expiration, and destination URL safety.
 */
public record RedirectResult(
        Long shortUrlId,
        String shortCode,
        URI targetUri,
        Instant expiresAt
) {
}
