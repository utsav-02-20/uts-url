package com.uts.urlshortener.service;

import com.uts.urlshortener.entity.ShortUrl;
import com.uts.urlshortener.repository.ShortUrlRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Performs case-sensitive short-code lookups against the authoritative data store.
 * Designed as the seam where Redis cache-aside logic will be added in Phase 13.
 */
@Service
@RequiredArgsConstructor
public class UrlLookupService {

    private final ShortUrlRepository shortUrlRepository;

    @Transactional(readOnly = true)
    public Optional<ShortUrl> findByShortCode(String shortCode) {
        if (shortCode == null || shortCode.isBlank()) {
            return Optional.empty();
        }
        return shortUrlRepository.findByShortCode(shortCode);
    }
}
