package com.uts.urlshortener.service;

import com.uts.urlshortener.dto.analytics.AnalyticsResponse;
import com.uts.urlshortener.dto.analytics.AnalyticsResponse.BreakdownItem;
import com.uts.urlshortener.dto.analytics.AnalyticsResponse.TimeSeriesPoint;
import com.uts.urlshortener.entity.ShortUrl;
import com.uts.urlshortener.exception.ResourceNotFoundException;
import com.uts.urlshortener.exception.ValidationException;
import com.uts.urlshortener.repository.ClickEventRepository;
import com.uts.urlshortener.repository.ShortUrlRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Computes owner-scoped click analytics and breakdowns for shortened URLs.
 */
@Service
public class AnalyticsService {

    private static final Duration DEFAULT_RANGE = Duration.ofDays(30);
    private static final Duration MAX_RANGE = Duration.ofDays(366);
    private static final int TOP_REFERRER_LIMIT = 10;

    private final ShortUrlRepository shortUrlRepository;
    private final ClickEventRepository clickEventRepository;
    private final Clock clock;

    @Autowired
    public AnalyticsService(
            ShortUrlRepository shortUrlRepository,
            ClickEventRepository clickEventRepository
    ) {
        this(shortUrlRepository, clickEventRepository, Clock.systemUTC());
    }

    public AnalyticsService(
            ShortUrlRepository shortUrlRepository,
            ClickEventRepository clickEventRepository,
            Clock clock
    ) {
        this.shortUrlRepository = shortUrlRepository;
        this.clickEventRepository = clickEventRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public AnalyticsResponse getAnalytics(Long userId, Long urlId, Instant requestedFrom, Instant requestedTo) {
        ShortUrl shortUrl = shortUrlRepository.findByIdAndUserIdAndDeletedFalse(urlId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Short URL not found"));

        Instant now = clock.instant();
        Instant to = requestedTo != null ? requestedTo : now;
        Instant from = requestedFrom != null ? requestedFrom : to.minus(DEFAULT_RANGE);

        if (from.isAfter(to)) {
            throw new ValidationException("Start date 'from' must not be after end date 'to'");
        }
        if (Duration.between(from, to).compareTo(MAX_RANGE) > 0) {
            throw new ValidationException("Analytics date range must not exceed 366 days");
        }

        long rangeClicks = clickEventRepository.countByShortUrlIdAndClickedAtBetween(urlId, from, to);
        List<Instant> timestamps = clickEventRepository.findTimestampsInRange(urlId, from, to);
        List<TimeSeriesPoint> clicksOverTime = buildDailySeries(from, to, timestamps);

        List<BreakdownItem> topReferrers = mapBreakdown(
                clickEventRepository.countByReferrerDomain(
                        urlId, from, to, PageRequest.of(0, TOP_REFERRER_LIMIT)
                )
        );
        List<BreakdownItem> browsers = mapBreakdown(
                clickEventRepository.countByBrowser(urlId, from, to)
        );
        List<BreakdownItem> devices = mapBreakdown(
                clickEventRepository.countByDeviceType(urlId, from, to)
        );

        return new AnalyticsResponse(
                shortUrl.getId(),
                shortUrl.getShortCode(),
                shortUrl.getClickCount(),
                rangeClicks,
                from,
                to,
                clicksOverTime,
                topReferrers,
                browsers,
                devices
        );
    }

    private List<TimeSeriesPoint> buildDailySeries(Instant from, Instant to, List<Instant> timestamps) {
        LocalDate startDate = from.atZone(ZoneOffset.UTC).toLocalDate();
        LocalDate endDate = to.atZone(ZoneOffset.UTC).toLocalDate();

        Map<LocalDate, Long> counts = new LinkedHashMap<>();
        for (LocalDate day = startDate; !day.isAfter(endDate); day = day.plusDays(1)) {
            counts.put(day, 0L);
        }

        for (Instant timestamp : timestamps) {
            LocalDate day = timestamp.atZone(ZoneOffset.UTC).toLocalDate();
            counts.computeIfPresent(day, (ignored, current) -> current + 1L);
        }

        List<TimeSeriesPoint> points = new ArrayList<>(counts.size());
        counts.forEach((date, clicks) -> points.add(new TimeSeriesPoint(date, clicks)));
        return points;
    }

    private List<BreakdownItem> mapBreakdown(List<Object[]> rows) {
        List<BreakdownItem> items = new ArrayList<>(rows.size());
        for (Object[] row : rows) {
            String label = row[0] != null ? row[0].toString() : "Unknown";
            long clicks = row[1] instanceof Number number ? number.longValue() : 0L;
            items.add(new BreakdownItem(label, clicks));
        }
        return items;
    }
}
