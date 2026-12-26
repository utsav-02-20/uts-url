package com.uts.urlshortener.service;

import com.uts.urlshortener.config.AnalyticsProperties;
import com.uts.urlshortener.dto.analytics.ClickEventData;
import com.uts.urlshortener.entity.ClickEvent;
import com.uts.urlshortener.entity.ShortUrl;
import com.uts.urlshortener.repository.ClickEventRepository;
import com.uts.urlshortener.repository.ShortUrlRepository;
import com.uts.urlshortener.util.ClickMetadataParser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Atomically persists a parsed {@link ClickEvent} and increments the parent link's click counter.
 */
@Service
@RequiredArgsConstructor
public class ClickEventPersistenceService {

    private final ClickEventRepository clickEventRepository;
    private final ShortUrlRepository shortUrlRepository;
    private final AnalyticsProperties analyticsProperties;

    @Transactional
    public ClickEvent persist(ClickEventData event) {
        String sanitizedReferrer = ClickMetadataParser.sanitizeReferrer(event.referrer());
        String referrerDomain = ClickMetadataParser.extractReferrerDomain(sanitizedReferrer);
        String sanitizedUserAgent = ClickMetadataParser.sanitizeUserAgent(event.userAgent());
        String browser = ClickMetadataParser.parseBrowser(sanitizedUserAgent);
        String deviceType = ClickMetadataParser.parseDeviceType(sanitizedUserAgent);
        String ipHash = ClickMetadataParser.hashIpAddress(
                event.clientIp(),
                analyticsProperties.getIpHashSalt()
        );

        ShortUrl shortUrlRef = shortUrlRepository.getReferenceById(event.shortUrlId());
        ClickEvent clickEvent = ClickEvent.builder()
                .shortUrl(shortUrlRef)
                .clickedAt(event.clickedAt())
                .referrer(sanitizedReferrer)
                .referrerDomain(referrerDomain)
                .userAgent(sanitizedUserAgent)
                .browser(browser)
                .deviceType(deviceType)
                .ipHash(ipHash)
                .build();

        ClickEvent saved = clickEventRepository.saveAndFlush(clickEvent);
        shortUrlRepository.incrementClickCount(event.shortUrlId());
        return saved;
    }
}
