package com.uts.urlshortener.service;

import com.uts.urlshortener.entity.ShortUrl;
import com.uts.urlshortener.entity.User;
import com.uts.urlshortener.repository.ShortUrlRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Isolates {@link ShortUrl} inserts in dedicated flushed transactions so retry loops
 * recover cleanly from database uniqueness constraint violations.
 */
@Service
@RequiredArgsConstructor
public class UrlPersistenceService {

    private final ShortUrlRepository shortUrlRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public ShortUrl saveNew(
            String shortCode,
            String originalUrl,
            boolean customAlias,
            Instant expiresAt,
            User owner,
            String idempotencyKey,
            String idempotencyRequestHash
    ) {
        ShortUrl shortUrl = ShortUrl.builder()
                .shortCode(shortCode)
                .originalUrl(originalUrl)
                .customAlias(customAlias)
                .active(true)
                .deleted(false)
                .expiresAt(expiresAt)
                .user(owner)
                .idempotencyKey(idempotencyKey)
                .idempotencyRequestHash(idempotencyRequestHash)
                .build();

        return shortUrlRepository.saveAndFlush(shortUrl);
    }
}
