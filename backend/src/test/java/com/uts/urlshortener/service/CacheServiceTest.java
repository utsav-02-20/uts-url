package com.uts.urlshortener.service;

import com.uts.urlshortener.config.CacheProperties;
import com.uts.urlshortener.dto.cache.UrlCacheEntry;
import com.uts.urlshortener.entity.ShortUrl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import tools.jackson.databind.ObjectMapper;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CacheServiceTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-12-30T10:00:00Z");

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private ObjectMapper objectMapper;
    private CacheProperties properties;
    private CacheService cacheService;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        properties = new CacheProperties();
        properties.setEnabled(true);
        properties.setKeyPrefix("url:code:");
        properties.setDefaultTtl(Duration.ofHours(1));
        properties.setNegativeTtl(Duration.ofSeconds(60));
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        cacheService = new CacheService(redisTemplate, objectMapper, properties, Clock.fixed(FIXED_NOW, ZoneOffset.UTC));
    }

    @Test
    void shouldRespectExpirationBasedTtlAndPreserveCaseSensitiveKeys() {
        ShortUrl expiringSoon = ShortUrl.builder()
                .id(1L)
                .shortCode("AbC123")
                .originalUrl("https://example.com")
                .active(true)
                .expiresAt(FIXED_NOW.plus(Duration.ofMinutes(5)))
                .build();

        cacheService.putShortUrl(expiringSoon);

        verify(valueOperations).set(eq("url:code:AbC123"), anyString(), eq(Duration.ofMinutes(5)));
    }

    @Test
    void shouldEvictAndSkipCachingAlreadyExpiredPositiveLinks() {
        ShortUrl expired = ShortUrl.builder()
                .id(2L)
                .shortCode("oldExp")
                .originalUrl("https://example.com")
                .active(true)
                .expiresAt(FIXED_NOW.minusSeconds(10))
                .build();

        cacheService.putShortUrl(expired);

        verify(redisTemplate).delete("url:code:oldExp");
        verify(valueOperations, never()).set(anyString(), anyString(), eq(Duration.ofHours(1)));
    }

    @Test
    void shouldEvictStaleExpiredEntryOnRead() {
        UrlCacheEntry stale = new UrlCacheEntry(
                3L, "stale1", "https://example.com", true, false, FIXED_NOW.minusSeconds(1), false
        );
        when(valueOperations.get("url:code:stale1")).thenReturn(objectMapper.writeValueAsString(stale));

        Optional<UrlCacheEntry> result = cacheService.getShortUrl("stale1");

        assertThat(result).isEmpty();
        verify(redisTemplate).delete("url:code:stale1");
    }

    @Test
    void shouldStoreNegativeCacheSentinelWithShortTtl() {
        cacheService.putNotFound("missing1");

        verify(valueOperations).set(eq("url:code:missing1"), anyString(), eq(Duration.ofSeconds(60)));
    }

    @Test
    void shouldFallbackGracefullyOnRedisOutage() {
        when(valueOperations.get("url:code:abc"))
                .thenThrow(new DataAccessResourceFailureException("Redis connection refused"));

        assertThat(cacheService.getShortUrl("abc")).isEmpty();
        verify(redisTemplate).delete("url:code:abc");
    }
}
