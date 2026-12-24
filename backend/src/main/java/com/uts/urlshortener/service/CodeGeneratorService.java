package com.uts.urlshortener.service;

import com.uts.urlshortener.config.UrlProperties;
import com.uts.urlshortener.exception.DuplicateResourceException;
import com.uts.urlshortener.repository.ShortUrlRepository;
import com.uts.urlshortener.validation.ReservedAliasValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.Locale;
import java.util.function.Function;

/**
 * Generates cryptographically random, case-sensitive Base62 short codes
 * and safely handles uniqueness collisions backed by the database constraint.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CodeGeneratorService {

    static final String ALPHABET = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";
    static final String SHORT_CODE_CONSTRAINT = "uk_short_urls_short_code";

    private final SecureRandom secureRandom = new SecureRandom();
    private final UrlProperties urlProperties;
    private final ShortUrlRepository shortUrlRepository;
    private final ReservedAliasValidator reservedAliasValidator;

    public String generateCode() {
        return generateCode(urlProperties.getShortCodeLength());
    }

    public String generateCode(int length) {
        if (length < 1) {
            throw new IllegalArgumentException("Short code length must be positive");
        }
        char[] chars = new char[length];
        for (int i = 0; i < length; i++) {
            chars[i] = ALPHABET.charAt(secureRandom.nextInt(ALPHABET.length()));
        }
        return new String(chars);
    }

    public String generateUniqueCode() {
        int maxAttempts = urlProperties.getMaxGenerationAttempts();
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            String candidate = generateCode();
            if (!reservedAliasValidator.isReserved(candidate)
                    && !shortUrlRepository.existsByShortCode(candidate)) {
                return candidate;
            }
            log.debug("Short-code candidate collision on attempt {}/{}", attempt, maxAttempts);
        }
        throw new IllegalStateException(
                "Failed to generate a unique short code after " + maxAttempts + " attempts"
        );
    }

    public void ensureCustomAliasAvailable(String customAlias) {
        if (shortUrlRepository.existsByShortCode(customAlias)) {
            throw new DuplicateResourceException("Custom alias '" + customAlias + "' is already in use");
        }
    }

    /**
     * Executes {@code persistOperation} with either the validated custom alias or a newly generated
     * short code, translating duplicate-key database races for custom aliases into
     * {@link DuplicateResourceException} and retrying generated codes on collision.
     *
     * <p>Note: Callers should ensure {@code persistOperation} flushes immediately and runs in its own
     * clean transaction boundary (e.g., {@code REQUIRES_NEW}) when backed by JPA/Hibernate.</p>
     */
    public <T> T executeWithUniqueCode(String customAlias, Function<String, T> persistOperation) {
        if (customAlias != null) {
            ensureCustomAliasAvailable(customAlias);
            try {
                return persistOperation.apply(customAlias);
            } catch (DataIntegrityViolationException ex) {
                if (isShortCodeConstraintViolation(ex, customAlias)) {
                    throw new DuplicateResourceException(
                            "Custom alias '" + customAlias + "' is already in use"
                    );
                }
                throw ex;
            }
        }

        int maxAttempts = urlProperties.getMaxGenerationAttempts();
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            String candidate = generateUniqueCode();
            try {
                return persistOperation.apply(candidate);
            } catch (DataIntegrityViolationException ex) {
                if (!isShortCodeConstraintViolation(ex, candidate)) {
                    throw ex;
                }
                log.debug("Concurrent short-code collision on attempt {}/{}", attempt, maxAttempts);
            }
        }
        throw new IllegalStateException(
                "Failed to persist a unique short code after " + maxAttempts + " attempts"
        );
    }

    private boolean isShortCodeConstraintViolation(DataIntegrityViolationException ex, String shortCode) {
        Throwable current = ex;
        while (current != null) {
            String message = current.getMessage();
            if (message != null) {
                String lower = message.toLowerCase(Locale.ROOT);
                if (lower.contains(SHORT_CODE_CONSTRAINT) || lower.contains("short_code")) {
                    return true;
                }
            }
            current = current.getCause();
        }
        return shortUrlRepository.existsByShortCode(shortCode);
    }
}
