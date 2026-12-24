package com.uts.urlshortener.dto.url;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;

/**
 * Request payload for shortening a URL with an optional custom alias and expiration timestamp.
 */
public record CreateUrlRequest(
        @NotBlank(message = "Original URL is required")
        @Size(max = 2048, message = "Original URL must not exceed 2048 characters")
        String originalUrl,

        @Size(max = 32, message = "Custom alias must not exceed 32 characters")
        String customAlias,

        @Future(message = "Expiration timestamp must be in the future")
        Instant expiresAt
) {
}
