package com.uts.urlshortener.service;

import com.uts.urlshortener.dto.common.PagedResponse;
import com.uts.urlshortener.dto.url.UpdateUrlRequest;
import com.uts.urlshortener.dto.url.UrlDetailsResponse;
import com.uts.urlshortener.dto.url.UrlFilterRequest;
import com.uts.urlshortener.entity.ShortUrl;
import com.uts.urlshortener.exception.ResourceNotFoundException;
import com.uts.urlshortener.exception.ValidationException;
import com.uts.urlshortener.mapper.UrlMapper;
import com.uts.urlshortener.repository.ShortUrlRepository;
import com.uts.urlshortener.validation.UrlValidator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Clock;
import java.time.Instant;
import java.util.Locale;
import java.util.Set;

/**
 * Provides owner-scoped listing, searching, sorting, detail retrieval,
 * expiration/status updates, and soft deletion for shortened URLs.
 */
@Service
public class UrlManagementService {

    static final int DEFAULT_PAGE = 0;
    static final int DEFAULT_SIZE = 20;
    static final int MAX_SIZE = 100;
    static final String DEFAULT_SORT_BY = "createdAt";
    static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "createdAt", "updatedAt", "clickCount", "expiresAt", "shortCode"
    );

    private final ShortUrlRepository shortUrlRepository;
    private final UrlMapper urlMapper;
    private final UrlValidator urlValidator;
    private final CacheService cacheService;
    private final Clock clock;

    @Autowired
    public UrlManagementService(
            ShortUrlRepository shortUrlRepository,
            UrlMapper urlMapper,
            UrlValidator urlValidator,
            CacheService cacheService
    ) {
        this(shortUrlRepository, urlMapper, urlValidator, cacheService, Clock.systemUTC());
    }

    public UrlManagementService(
            ShortUrlRepository shortUrlRepository,
            UrlMapper urlMapper,
            UrlValidator urlValidator,
            CacheService cacheService,
            Clock clock
    ) {
        this.shortUrlRepository = shortUrlRepository;
        this.urlMapper = urlMapper;
        this.urlValidator = urlValidator;
        this.cacheService = cacheService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PagedResponse<UrlDetailsResponse> listUrls(Long userId, UrlFilterRequest filter) {
        Pageable pageable = buildPageable(filter);
        String searchPattern = buildSearchPattern(filter != null ? filter.search() : null);
        Boolean activeFilter = filter != null ? filter.active() : null;

        Instant now = clock.instant();
        Page<UrlDetailsResponse> page = shortUrlRepository
                .findAllByUserIdFiltered(userId, activeFilter, searchPattern, pageable)
                .map(shortUrl -> urlMapper.toDetailsResponse(shortUrl, now));

        return PagedResponse.from(page);
    }

    @Transactional(readOnly = true)
    public UrlDetailsResponse getUrlDetails(Long userId, Long urlId) {
        ShortUrl shortUrl = findOwnedActiveRecord(userId, urlId);
        return urlMapper.toDetailsResponse(shortUrl, clock.instant());
    }

    @Transactional
    public UrlDetailsResponse updateUrl(Long userId, Long urlId, UpdateUrlRequest request) {
        boolean clearExpiration = Boolean.TRUE.equals(request.clearExpiration());
        boolean hasExpiration = request.expiresAt() != null;
        boolean hasActive = request.active() != null;

        if (!hasActive && !hasExpiration && !clearExpiration) {
            throw new ValidationException("At least one field (active, expiresAt, or clearExpiration) must be provided");
        }
        if (clearExpiration && hasExpiration) {
            throw new ValidationException("Cannot specify both expiresAt and clearExpiration=true");
        }

        ShortUrl shortUrl = findOwnedActiveRecord(userId, urlId);

        if (clearExpiration) {
            shortUrl.setExpiresAt(null);
        } else if (hasExpiration) {
            shortUrl.setExpiresAt(urlValidator.validateExpiration(request.expiresAt()));
        }

        if (hasActive) {
            shortUrl.setActive(request.active());
        }

        ShortUrl saved = shortUrlRepository.saveAndFlush(shortUrl);
        evictAfterCommit(saved.getShortCode());
        return urlMapper.toDetailsResponse(saved, clock.instant());
    }

    @Transactional
    public void deleteUrl(Long userId, Long urlId) {
        ShortUrl shortUrl = findOwnedActiveRecord(userId, urlId);
        shortUrl.setDeleted(true);
        shortUrl.setActive(false);
        shortUrl.setDeletedAt(clock.instant());
        shortUrlRepository.saveAndFlush(shortUrl);
        evictAfterCommit(shortUrl.getShortCode());
    }

    private void evictAfterCommit(String shortCode) {
        if (cacheService == null) {
            return;
        }
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    cacheService.evictShortUrl(shortCode);
                }
            });
        } else {
            cacheService.evictShortUrl(shortCode);
        }
    }

    private ShortUrl findOwnedActiveRecord(Long userId, Long urlId) {
        return shortUrlRepository.findByIdAndUserIdAndDeletedFalse(urlId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Short URL not found"));
    }

    private Pageable buildPageable(UrlFilterRequest filter) {
        int page = (filter != null && filter.page() != null) ? filter.page() : DEFAULT_PAGE;
        int size = (filter != null && filter.size() != null) ? filter.size() : DEFAULT_SIZE;
        String sortBy = (filter != null && filter.sortBy() != null && !filter.sortBy().isBlank())
                ? filter.sortBy().trim()
                : DEFAULT_SORT_BY;
        String sortDir = (filter != null && filter.sortDir() != null && !filter.sortDir().isBlank())
                ? filter.sortDir().trim().toLowerCase(Locale.ROOT)
                : "desc";

        if (page < 0) {
            throw new ValidationException("Page index must be 0 or greater");
        }
        if (size < 1 || size > MAX_SIZE) {
            throw new ValidationException("Page size must be between 1 and " + MAX_SIZE);
        }
        if (!ALLOWED_SORT_FIELDS.contains(sortBy)) {
            throw new ValidationException("Unsupported sortBy field: " + sortBy);
        }

        Sort.Direction direction = switch (sortDir) {
            case "asc" -> Sort.Direction.ASC;
            case "desc" -> Sort.Direction.DESC;
            default -> throw new ValidationException("sortDir must be 'asc' or 'desc'");
        };

        return PageRequest.of(page, size, Sort.by(direction, sortBy));
    }

    private String buildSearchPattern(String rawSearch) {
        if (rawSearch == null) {
            return null;
        }
        String trimmed = rawSearch.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        String escaped = trimmed.toLowerCase(Locale.ROOT)
                .replace("!", "!!")
                .replace("%", "!%")
                .replace("_", "!_");
        return "%" + escaped + "%";
    }
}
