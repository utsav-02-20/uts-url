package com.uts.urlshortener.service;

import com.uts.urlshortener.config.AnalyticsProperties;
import com.uts.urlshortener.dto.analytics.ClickEventData;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Bounded asynchronous click-event processor with retry and drop counters.
 *
 * <p>Best-effort delivery: events may be dropped if the bounded queue saturates
 * or if the JVM terminates abruptly before queued work drains.</p>
 */
@Slf4j
@Service
public class AsyncClickEventProcessor implements ClickEventProcessor {

    private final Executor clickEventExecutor;
    private final ClickEventPersistenceService persistenceService;
    private final AnalyticsProperties analyticsProperties;

    private final AtomicLong processedCount = new AtomicLong();
    private final AtomicLong droppedCount = new AtomicLong();
    private final AtomicLong failedCount = new AtomicLong();

    public AsyncClickEventProcessor(
            @Qualifier("clickEventExecutor") Executor clickEventExecutor,
            ClickEventPersistenceService persistenceService,
            AnalyticsProperties analyticsProperties
    ) {
        this.clickEventExecutor = clickEventExecutor;
        this.persistenceService = persistenceService;
        this.analyticsProperties = analyticsProperties;
    }

    @Override
    public void submit(ClickEventData event) {
        if (!analyticsProperties.isEnabled() || event == null || event.shortUrlId() == null) {
            return;
        }
        try {
            clickEventExecutor.execute(() -> processWithRetry(event));
        } catch (RejectedExecutionException ex) {
            long drops = droppedCount.incrementAndGet();
            log.warn("Analytics queue full; dropped click event for shortCode='{}' (totalDropped={})",
                    event.shortCode(), drops);
        }
    }

    void processWithRetry(ClickEventData event) {
        int maxAttempts = Math.max(1, analyticsProperties.getMaxRetryAttempts());
        long backoffMs = Math.max(0L, analyticsProperties.getRetryBackoffMs());

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                persistenceService.persist(event);
                processedCount.incrementAndGet();
                return;
            } catch (RuntimeException ex) {
                if (attempt == maxAttempts) {
                    long failures = failedCount.incrementAndGet();
                    log.error("Failed to persist click event for shortCode='{}' after {} attempts (totalFailed={})",
                            event.shortCode(), maxAttempts, failures, ex);
                    return;
                }
                log.warn("Retrying click event persistence for shortCode='{}' (attempt {}/{})",
                        event.shortCode(), attempt, maxAttempts);
                sleepQuietly(backoffMs * attempt);
            }
        }
    }

    public long getProcessedCount() {
        return processedCount.get();
    }

    public long getDroppedCount() {
        return droppedCount.get();
    }

    public long getFailedCount() {
        return failedCount.get();
    }

    private void sleepQuietly(long millis) {
        if (millis <= 0) {
            return;
        }
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }
}
