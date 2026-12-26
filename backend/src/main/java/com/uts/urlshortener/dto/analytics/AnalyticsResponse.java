package com.uts.urlshortener.dto.analytics;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * Aggregated analytics payload returned for an owned shortened URL.
 */
public record AnalyticsResponse(
        Long urlId,
        String shortCode,
        long totalClicks,
        long rangeClicks,
        Instant from,
        Instant to,
        List<TimeSeriesPoint> clicksOverTime,
        List<BreakdownItem> topReferrers,
        List<BreakdownItem> browsers,
        List<BreakdownItem> devices
) {
    public record TimeSeriesPoint(LocalDate date, long clicks) {
    }

    public record BreakdownItem(String label, long clicks) {
    }
}
