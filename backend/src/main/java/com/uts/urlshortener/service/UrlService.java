package com.uts.urlshortener.service;

import com.uts.urlshortener.dto.url.CreateUrlRequest;
import com.uts.urlshortener.dto.url.UrlResponse;
import com.uts.urlshortener.entity.ShortUrl;
import com.uts.urlshortener.entity.User;
import com.uts.urlshortener.exception.DuplicateResourceException;
import com.uts.urlshortener.exception.ResourceNotFoundException;
import com.uts.urlshortener.exception.ValidationException;
import com.uts.urlshortener.mapper.UrlMapper;
import com.uts.urlshortener.repository.ShortUrlRepository;
import com.uts.urlshortener.repository.UserRepository;
import com.uts.urlshortener.util.TokenHashUtil;
import com.uts.urlshortener.validation.UrlValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Optional;

/**
 * Orchestrates URL validation, idempotency checks, short-code generation,
 * owner association, and resilient persistence for URL creation.
 */
@Service
@RequiredArgsConstructor
public class UrlService {

    private static final int MAX_IDEMPOTENCY_KEY_LENGTH = 128;

    private final UrlValidator urlValidator;
    private final CodeGeneratorService codeGeneratorService;
    private final UrlPersistenceService urlPersistenceService;
    private final ShortUrlRepository shortUrlRepository;
    private final UserRepository userRepository;
    private final UrlMapper urlMapper;
    private final CacheService cacheService;

    public CreatedUrl createShortUrl(CreateUrlRequest request, Long userId, String rawIdempotencyKey) {
        String normalizedUrl = urlValidator.validateAndNormalizeUrl(request.originalUrl());
        String validatedAlias = urlValidator.validateCustomAlias(request.customAlias());
        Instant validatedExpiresAt = urlValidator.validateExpiration(request.expiresAt());

        String idempotencyKey = normalizeIdempotencyKey(rawIdempotencyKey);
        String requestHash = idempotencyKey != null
                ? computeRequestHash(normalizedUrl, validatedAlias, validatedExpiresAt)
                : null;

        if (idempotencyKey != null) {
            Optional<CreatedUrl> existing = findIdempotentReplay(userId, idempotencyKey, requestHash);
            if (existing.isPresent()) {
                return existing.get();
            }
        }

        User owner = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        boolean isCustomAlias = validatedAlias != null;
        try {
            ShortUrl saved = codeGeneratorService.executeWithUniqueCode(
                    validatedAlias,
                    shortCode -> urlPersistenceService.saveNew(
                            shortCode,
                            normalizedUrl,
                            isCustomAlias,
                            validatedExpiresAt,
                            owner,
                            idempotencyKey,
                            requestHash
                    )
            );
            // Clear any prior negative cache entry for this short code immediately.
            cacheService.evictShortUrl(saved.getShortCode());
            return new CreatedUrl(urlMapper.toResponse(saved), false);
        } catch (DataIntegrityViolationException | DuplicateResourceException ex) {
            if (idempotencyKey != null) {
                Optional<CreatedUrl> replay = findIdempotentReplay(userId, idempotencyKey, requestHash);
                if (replay.isPresent()) {
                    return replay.get();
                }
            }
            throw ex;
        }
    }

    private Optional<CreatedUrl> findIdempotentReplay(Long userId, String idempotencyKey, String requestHash) {
        return shortUrlRepository.findByUserIdAndIdempotencyKey(userId, idempotencyKey)
                .map(existing -> {
                    if (!requestHash.equals(existing.getIdempotencyRequestHash())) {
                        throw new DuplicateResourceException(
                                "Idempotency-Key was already used with a different request payload"
                        );
                    }
                    return new CreatedUrl(urlMapper.toResponse(existing), true);
                });
    }

    private String normalizeIdempotencyKey(String rawKey) {
        if (rawKey == null) {
            return null;
        }
        String trimmed = rawKey.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        if (trimmed.length() > MAX_IDEMPOTENCY_KEY_LENGTH) {
            throw new ValidationException(
                    "Idempotency-Key must not exceed " + MAX_IDEMPOTENCY_KEY_LENGTH + " characters"
            );
        }
        for (int i = 0; i < trimmed.length(); i++) {
            char ch = trimmed.charAt(i);
            if (ch <= 0x1F || ch == 0x7F || Character.isWhitespace(ch)) {
                throw new ValidationException(
                        "Idempotency-Key must not contain whitespace or control characters"
                );
            }
        }
        return trimmed;
    }

    private String computeRequestHash(String normalizedUrl, String customAlias, Instant expiresAt) {
        String canonicalPayload = normalizedUrl
                + "\n" + (customAlias != null ? customAlias : "")
                + "\n" + (expiresAt != null ? expiresAt.toString() : "");
        return TokenHashUtil.sha256Hex(canonicalPayload);
    }

    /**
     * Outcome of a URL creation request, indicating whether the response is an idempotent replay.
     */
    public record CreatedUrl(UrlResponse response, boolean replayed) {
    }
}
