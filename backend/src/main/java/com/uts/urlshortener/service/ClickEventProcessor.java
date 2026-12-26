package com.uts.urlshortener.service;

import com.uts.urlshortener.dto.analytics.ClickEventData;

/**
 * Abstraction for recording redirect click events off the critical redirect path.
 *
 * <p>Current implementation: {@link AsyncClickEventProcessor} (bounded in-memory executor,
 * best-effort delivery with retries).</p>
 *
 * <p>Production durability path (Task 11.14): replace this bean with a transactional outbox
 * writer or durable message-queue producer (e.g., Kafka / RabbitMQ / SQS) without modifying
 * {@code RedirectController}.</p>
 */
public interface ClickEventProcessor {

    void submit(ClickEventData event);
}
