package com.uts.urlshortener.service;

import com.uts.urlshortener.config.RateLimitProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Enforces fixed-window IP-based and user-based rate limits using Redis atomic counters
 * when available, falling back cleanly to a thread-safe in-memory limiter if Redis is
 * disabled or unavailable.
 */
@Slf4j
@Service
public class RateLimitService {

    private static final String KEY_PREFIX = "rl:";

    private final StringRedisTemplate redisTemplate;
    private final RateLimitProperties properties;
    private final Clock clock;

    private final ConcurrentHashMap<String, WindowCounter> localCounters = new ConcurrentHashMap<>();
    private final AtomicInteger opsSinceCleanup = new AtomicInteger();

    @Autowired
    public RateLimitService(
            ObjectProvider<StringRedisTemplate> redisTemplateProvider,
            RateLimitProperties properties
    ) {
        this(redisTemplateProvider.getIfAvailable(), properties, Clock.systemUTC());
    }

    public RateLimitService(
            StringRedisTemplate redisTemplate,
            RateLimitProperties properties,
            Clock clock
    ) {
        this.redisTemplate = redisTemplate;
        this.properties = properties;
        this.clock = clock;
    }

    public RateLimitResult checkIpLimit(String clientIp) {
        String key = "ip:" + normalizeIdentifier(clientIp);
        return consume(key, properties.getIpRequestsPerWindow());
    }

    public RateLimitResult checkAuthIpLimit(String clientIp) {
        String key = "auth:ip:" + normalizeIdentifier(clientIp);
        return consume(key, properties.getAuthRequestsPerWindow());
    }

    public RateLimitResult checkUserLimit(Long userId) {
        String key = "user:" + userId;
        return consume(key, properties.getUserRequestsPerWindow());
    }

    public RateLimitResult consume(String bucketKey, long limit) {
        if (!properties.isEnabled()) {
            return new RateLimitResult(true, limit, limit, 0);
        }

        Duration window = properties.getWindow();
        long windowSeconds = Math.max(1L, window.toSeconds());
        long nowMillis = clock.millis();
        long windowMillis = Math.max(1000L, window.toMillis());
        long windowId = nowMillis / windowMillis;
        long retryAfterSeconds = Math.max(1L, ((windowId + 1) * windowMillis - nowMillis + 999) / 1000);

        if (redisTemplate != null) {
            try {
                String redisKey = KEY_PREFIX + bucketKey + ":" + windowId;
                Long current = redisTemplate.opsForValue().increment(redisKey);
                if (current != null && current == 1L) {
                    redisTemplate.expire(redisKey, Duration.ofSeconds(windowSeconds + 1));
                }
                long count = current != null ? current : 1L;
                boolean allowed = count <= limit;
                long remaining = Math.max(0L, limit - count);
                return new RateLimitResult(allowed, limit, remaining, allowed ? 0 : retryAfterSeconds);
            } catch (RuntimeException ex) {
                log.warn("Redis rate limiter unavailable for bucket='{}'; falling back to local counter ({})",
                        bucketKey, ex.getMessage());
            }
        }

        return consumeLocally(bucketKey, windowId, limit, retryAfterSeconds);
    }

    private RateLimitResult consumeLocally(String bucketKey, long windowId, long limit, long retryAfterSeconds) {
        cleanupExpiredLocalCounters(windowId);

        WindowCounter counter = localCounters.compute(bucketKey, (key, existing) -> {
            if (existing == null || existing.windowId != windowId) {
                return new WindowCounter(windowId, 1L);
            }
            existing.count += 1L;
            return existing;
        });

        boolean allowed = counter.count <= limit;
        long remaining = Math.max(0L, limit - counter.count);
        return new RateLimitResult(allowed, limit, remaining, allowed ? 0 : retryAfterSeconds);
    }

    private void cleanupExpiredLocalCounters(long currentWindowId) {
        if (opsSinceCleanup.incrementAndGet() % 512 == 0) {
            localCounters.entrySet().removeIf(entry -> entry.getValue().windowId < currentWindowId);
        }
    }

    private String normalizeIdentifier(String identifier) {
        return (identifier == null || identifier.isBlank()) ? "unknown" : identifier.trim();
    }

    private static final class WindowCounter {
        private final long windowId;
        private long count;

        private WindowCounter(long windowId, long count) {
            this.windowId = windowId;
            this.count = count;
        }
    }

    public record RateLimitResult(
            boolean allowed,
            long limit,
            long remaining,
            long retryAfterSeconds
    ) {
    }
}
