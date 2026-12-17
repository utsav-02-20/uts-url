package com.uts.urlshortener.dto.auth;

import com.uts.urlshortener.entity.Role;

import java.time.Instant;

/**
 * Public representation of an authenticated user (never includes password hashes).
 */
public record UserResponse(
        Long id,
        String email,
        String fullName,
        Role role,
        Instant createdAt
) {
}
