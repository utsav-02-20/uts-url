package com.uts.urlshortener.service;

import com.uts.urlshortener.dto.cache.UrlCacheEntry;
import com.uts.urlshortener.entity.ShortUrl;
import com.uts.urlshortener.repository.ShortUrlRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Performs case-sensitive short-code lookups using cache-aside Redis caching
 * backed by MySQL as the authoritative source of truth.
 */
@Service
@RequiredArgsConstructor
public class UrlLookupService {

    private final ShortUrlRepository shortUrlRepository;
    private final CacheService cacheService;

    @Transactional(readOnly = true)
    public Optional<ShortUrl> findByShortCode(String shortCode) {
        if (shortCode == null || shortCode.isBlank()) {
            return Optional.empty();
        }
        return shortUrlRepository.findByShortCode(shortCode);
    }

    @Transactional(readOnly = true)
    public Optional<UrlCacheEntry> resolveShortCode(String shortCode) {
        if (shortCode == null || shortCode.isBlank()) {
            return Optional.empty();
        }

        Optional<UrlCacheEntry> cached = cacheService.getShortUrl(shortCode);
        if (cached.isPresent()) {
            UrlCacheEntry entry = cached.get();
            return entry.notFound() ? Optional.empty() : Optional.of(entry);
        }

        Optional<ShortUrl> dbResult = shortUrlRepository.findByShortCode(shortCode);
        if (dbResult.isEmpty()) {
            cacheService.putNotFound(shortCode);
            return Optional.empty();
        }

        ShortUrl entity = dbResult.get();
        cacheService.putShortUrl(entity);
        return Optional.of(UrlCacheEntry.fromEntity(entity));
    }
}
