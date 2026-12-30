package com.uts.urlshortener.service;

import com.uts.urlshortener.config.RateLimitProperties;
import com.uts.urlshortener.service.RateLimitService.RateLimitResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RateLimitServiceTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-12-30T10:00:15Z");

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @Test
    void shouldUseRedisAtomicIncrementAndSetExpiryOnFirstHit() {
        RateLimitProperties props = new RateLimitProperties();
        props.setWindow(Duration.ofMinutes(1));
        props.setUserRequestsPerWindow(2);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.increment(anyString())).thenReturn(1L, 2L, 3L);

        RateLimitService service = new RateLimitService(
                redisTemplate, props, Clock.fixed(FIXED_NOW, ZoneOffset.UTC)
        );

        RateLimitResult first = service.checkUserLimit(42L);
        RateLimitResult second = service.checkUserLimit(42L);
        RateLimitResult third = service.checkUserLimit(42L);

        assertThat(first.allowed()).isTrue();
        assertThat(first.remaining()).isEqualTo(1);
        assertThat(second.allowed()).isTrue();
        assertThat(second.remaining()).isZero();
        assertThat(third.allowed()).isFalse();
        assertThat(third.retryAfterSeconds()).isPositive();
        verify(redisTemplate).expire(anyString(), eq(Duration.ofSeconds(61)));
    }

    @Test
    void shouldFallbackToLocalLimiterWhenRedisIsUnavailable() {
        RateLimitProperties props = new RateLimitProperties();
        props.setWindow(Duration.ofMinutes(1));
        props.setIpRequestsPerWindow(1);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.increment(anyString()))
                .thenThrow(new DataAccessResourceFailureException("Redis down"));

        RateLimitService service = new RateLimitService(
                redisTemplate, props, Clock.fixed(FIXED_NOW, ZoneOffset.UTC)
        );

        assertThat(service.checkIpLimit("203.0.113.10").allowed()).isTrue();
        assertThat(service.checkIpLimit("203.0.113.10").allowed()).isFalse();
        assertThat(service.checkIpLimit("203.0.113.11").allowed()).isTrue();
    }

    @Test
    void shouldEnforceExactLimitUnderConcurrentRequests() throws Exception {
        RateLimitProperties props = new RateLimitProperties();
        props.setWindow(Duration.ofMinutes(1));
        props.setIpRequestsPerWindow(5);

        RateLimitService service = new RateLimitService(
                (StringRedisTemplate) null, props, Clock.fixed(FIXED_NOW, ZoneOffset.UTC)
        );

        int threads = 20;
        AtomicInteger allowedCount = new AtomicInteger();
        AtomicInteger rejectedCount = new AtomicInteger();
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            List<Callable<Void>> tasks = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                tasks.add(() -> {
                    if (service.checkIpLimit("198.51.100.5").allowed()) {
                        allowedCount.incrementAndGet();
                    } else {
                        rejectedCount.incrementAndGet();
                    }
                    return null;
                });
            }
            for (Future<Void> future : pool.invokeAll(tasks)) {
                future.get();
            }
        } finally {
            pool.shutdown();
        }

        assertThat(allowedCount.get()).isEqualTo(5);
        assertThat(rejectedCount.get()).isEqualTo(15);
    }
}
