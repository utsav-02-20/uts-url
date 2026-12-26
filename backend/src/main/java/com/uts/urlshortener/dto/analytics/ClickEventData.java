package com.uts.urlshortener.dto.analytics;

import java.time.Instant;

/**
 * Raw click metadata captured on redirect and handed off to a {@code ClickEventProcessor}.
 */
public record ClickEventData(
        Long shortUrlId,
        String shortCode,
        Instant clickedAt,
        String referrer,
        String userAgent,
        String clientIp
) {
}
