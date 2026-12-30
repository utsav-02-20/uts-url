package com.uts.urlshortener.service;

import com.uts.urlshortener.dto.cache.UrlCacheEntry;
import com.uts.urlshortener.entity.ShortUrl;
import com.uts.urlshortener.repository.ShortUrlRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UrlLookupServiceCacheTest {

    @Mock
    private ShortUrlRepository shortUrlRepository;

    @Mock
    private CacheService cacheService;

    @InjectMocks
    private UrlLookupService urlLookupService;

    @Test
    void shouldServePositiveCacheHitWithoutQueryingDatabase() {
        UrlCacheEntry hit = new UrlCacheEntry(1L, "Hit1", "https://example.com", true, false, null, false);
        when(cacheService.getShortUrl("Hit1")).thenReturn(Optional.of(hit));

        assertThat(urlLookupService.resolveShortCode("Hit1")).contains(hit);
        verifyNoInteractions(shortUrlRepository);
    }

    @Test
    void shouldServeNegativeCacheHitWithoutQueryingDatabase() {
        when(cacheService.getShortUrl("Miss1")).thenReturn(Optional.of(UrlCacheEntry.missing("Miss1")));

        assertThat(urlLookupService.resolveShortCode("Miss1")).isEmpty();
        verifyNoInteractions(shortUrlRepository);
    }

    @Test
    void shouldPopulatePositiveCacheOnDatabaseHitAndNegativeCacheOnDatabaseMiss() {
        ShortUrl entity = ShortUrl.builder()
                .id(5L)
                .shortCode("DbHit")
                .originalUrl("https://example.com/db")
                .active(true)
                .build();
        when(cacheService.getShortUrl("DbHit")).thenReturn(Optional.empty());
        when(shortUrlRepository.findByShortCode("DbHit")).thenReturn(Optional.of(entity));

        assertThat(urlLookupService.resolveShortCode("DbHit")).isPresent();
        verify(cacheService).putShortUrl(entity);

        when(cacheService.getShortUrl("DbMiss")).thenReturn(Optional.empty());
        when(shortUrlRepository.findByShortCode("DbMiss")).thenReturn(Optional.empty());

        assertThat(urlLookupService.resolveShortCode("DbMiss")).isEmpty();
        verify(cacheService).putNotFound("DbMiss");
    }
}
