package com.uts.urlshortener.dto.auth;

import jakarta.validation.constraints.NotBlank;

/**
 * Request payload carrying a refresh token for rotation or revocation.
 */
public record RefreshTokenRequest(
        @NotBlank(message = "Refresh token is required")
        String refreshToken
) {
}
