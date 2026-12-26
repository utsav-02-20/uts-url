package com.uts.urlshortener.service;

import com.uts.urlshortener.config.AnalyticsProperties;
import com.uts.urlshortener.dto.analytics.ClickEventData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class AsyncClickEventProcessorTest {

    @Mock
    private ClickEventPersistenceService persistenceService;

    private final ClickEventData sampleEvent = new ClickEventData(
            1L, "AbC123", Instant.parse("2026-12-26T10:00:00Z"),
            "https://example.com", "Mozilla/5.0 Chrome/131.0", "198.51.100.7"
    );

    @Test
    void shouldSkipProcessingWhenAnalyticsDisabled() {
        AnalyticsProperties properties = new AnalyticsProperties();
        properties.setEnabled(false);
        AsyncClickEventProcessor processor = new AsyncClickEventProcessor(Runnable::run, persistenceService, properties);

        processor.submit(sampleEvent);

        assertThat(processor.getProcessedCount()).isZero();
        verifyNoInteractions(persistenceService);
    }

    @Test
    void shouldCountDroppedEventWhenBoundedQueueRejectsExecution() {
        AnalyticsProperties properties = new AnalyticsProperties();
        Executor rejectingExecutor = cmd -> {
            throw new RejectedExecutionException("queue full");
        };
        AsyncClickEventProcessor processor = new AsyncClickEventProcessor(rejectingExecutor, persistenceService, properties);

        processor.submit(sampleEvent);

        assertThat(processor.getDroppedCount()).isEqualTo(1);
        assertThat(processor.getProcessedCount()).isZero();
        verifyNoInteractions(persistenceService);
    }

    @Test
    void shouldRetryTransientFailureAndEventuallySucceed() {
        AnalyticsProperties properties = new AnalyticsProperties();
        properties.setMaxRetryAttempts(3);
        properties.setRetryBackoffMs(0);
        AtomicInteger calls = new AtomicInteger();

        doAnswer(inv -> {
            if (calls.incrementAndGet() < 3) {
                throw new RuntimeException("transient DB error");
            }
            return null;
        }).when(persistenceService).persist(any(ClickEventData.class));

        AsyncClickEventProcessor processor = new AsyncClickEventProcessor(Runnable::run, persistenceService, properties);
        processor.submit(sampleEvent);

        assertThat(calls.get()).isEqualTo(3);
        assertThat(processor.getProcessedCount()).isEqualTo(1);
        assertThat(processor.getFailedCount()).isZero();
    }

    @Test
    void shouldIncrementFailedCountAfterExhaustingRetries() {
        AnalyticsProperties properties = new AnalyticsProperties();
        properties.setMaxRetryAttempts(2);
        properties.setRetryBackoffMs(0);

        doThrow(new RuntimeException("persistent DB error"))
                .when(persistenceService).persist(any(ClickEventData.class));

        AsyncClickEventProcessor processor = new AsyncClickEventProcessor(Runnable::run, persistenceService, properties);
        processor.submit(sampleEvent);

        assertThat(processor.getProcessedCount()).isZero();
        assertThat(processor.getFailedCount()).isEqualTo(1);
    }
}
