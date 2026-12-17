package com.uts.urlshortener.dto.auth;

/**
 * Authentication response containing JWT access token, refresh token, and user summary.
 */
public record AuthResponse(
        String tokenType,
        String accessToken,
        long expiresInSeconds,
        String refreshToken,
        UserResponse user
) {
}
