package com.uts.urlshortener.service;

import com.uts.urlshortener.config.CacheProperties;
import com.uts.urlshortener.dto.cache.UrlCacheEntry;
import com.uts.urlshortener.entity.ShortUrl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/**
 * Manages cache-aside Redis entries for case-sensitive short-code lookups with
 * expiration-aware TTLs, negative caching, and graceful fallback on Redis outages.
 */
@Slf4j
@Service
public class CacheService {

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final CacheProperties cacheProperties;
    private final Clock clock;

    @Autowired
    public CacheService(
            ObjectProvider<StringRedisTemplate> redisTemplateProvider,
            ObjectMapper objectMapper,
            CacheProperties cacheProperties
    ) {
        this(redisTemplateProvider.getIfAvailable(), objectMapper, cacheProperties, Clock.systemUTC());
    }

    public CacheService(
            StringRedisTemplate redisTemplate,
            ObjectMapper objectMapper,
            CacheProperties cacheProperties,
            Clock clock
    ) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.cacheProperties = cacheProperties;
        this.clock = clock;
    }

    public Optional<UrlCacheEntry> getShortUrl(String shortCode) {
        if (!isAvailable() || shortCode == null || shortCode.isBlank()) {
            return Optional.empty();
        }
        String key = buildKey(shortCode);
        try {
            String raw = redisTemplate.opsForValue().get(key);
            if (raw == null || raw.isBlank()) {
                return Optional.empty();
            }
            UrlCacheEntry entry = objectMapper.readValue(raw, UrlCacheEntry.class);
            if (!entry.notFound() && entry.isExpiredAt(clock.instant())) {
                // Never serve a stale positive entry whose expiration time has passed.
                evictShortUrl(shortCode);
                return Optional.empty();
            }
            return Optional.of(entry);
        } catch (RuntimeException ex) {
            log.warn("Redis read failed for shortCode='{}'; falling back to database ({})",
                    shortCode, ex.getMessage());
            safeDelete(key);
            return Optional.empty();
        }
    }

    public void putShortUrl(ShortUrl shortUrl) {
        if (!isAvailable() || shortUrl == null || shortUrl.getShortCode() == null) {
            return;
        }
        Instant now = clock.instant();
        Duration ttl = computeTtl(shortUrl, now);
        if (ttl == null) {
            // Link is already expired; ensure no stale positive entry remains.
            evictShortUrl(shortUrl.getShortCode());
            return;
        }
        writeEntry(shortUrl.getShortCode(), UrlCacheEntry.fromEntity(shortUrl), ttl);
    }

    public void putNotFound(String shortCode) {
        if (!isAvailable() || shortCode == null || shortCode.isBlank()) {
            return;
        }
        Duration ttl = cacheProperties.getNegativeTtl();
        if (ttl == null || ttl.isZero() || ttl.isNegative()) {
            return;
        }
        writeEntry(shortCode, UrlCacheEntry.missing(shortCode), ttl);
    }

    public void evictShortUrl(String shortCode) {
        if (!isAvailable() || shortCode == null || shortCode.isBlank()) {
            return;
        }
        safeDelete(buildKey(shortCode));
    }

    private Duration computeTtl(ShortUrl shortUrl, Instant now) {
        Duration defaultTtl = cacheProperties.getDefaultTtl();
        if (defaultTtl == null || defaultTtl.isZero() || defaultTtl.isNegative()) {
            return null;
        }
        if (shortUrl.isDeleted() || !shortUrl.isActive()) {
            Duration negativeTtl = cacheProperties.getNegativeTtl();
            return negativeTtl.compareTo(defaultTtl) < 0 ? negativeTtl : defaultTtl;
        }
        if (shortUrl.getExpiresAt() != null) {
            Duration remaining = Duration.between(now, shortUrl.getExpiresAt());
            if (remaining.isZero() || remaining.isNegative()) {
                return null;
            }
            return remaining.compareTo(defaultTtl) < 0 ? remaining : defaultTtl;
        }
        return defaultTtl;
    }

    private void writeEntry(String shortCode, UrlCacheEntry entry, Duration ttl) {
        String key = buildKey(shortCode);
        try {
            String json = objectMapper.writeValueAsString(entry);
            redisTemplate.opsForValue().set(key, json, ttl);
        } catch (RuntimeException ex) {
            log.warn("Redis write failed for shortCode='{}'; continuing without cache ({})",
                    shortCode, ex.getMessage());
        }
    }

    private void safeDelete(String key) {
        try {
            redisTemplate.delete(key);
        } catch (RuntimeException ex) {
            log.warn("Redis eviction failed for key='{}' ({})", key, ex.getMessage());
        }
    }

    private boolean isAvailable() {
        return cacheProperties.isEnabled() && redisTemplate != null;
    }

    private String buildKey(String shortCode) {
        return cacheProperties.getKeyPrefix() + shortCode;
    }
}
