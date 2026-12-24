package com.uts.urlshortener.service;

import com.uts.urlshortener.dto.redirect.RedirectResult;
import com.uts.urlshortener.entity.ShortUrl;
import com.uts.urlshortener.exception.LinkGoneException;
import com.uts.urlshortener.exception.ResourceNotFoundException;
import com.uts.urlshortener.exception.ValidationException;
import com.uts.urlshortener.validation.UrlValidator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.time.Clock;
import java.time.Instant;
import java.util.regex.Pattern;

/**
 * Resolves a public short code into a verified HTTP 302 redirect target,
 * enforcing existence, active/non-deleted status, expiration, and destination safety.
 */
@Slf4j
@Service
public class RedirectService {

    private static final Pattern SHORT_CODE_PATTERN = Pattern.compile("^[A-Za-z0-9_-]{1,32}$");

    private final UrlLookupService urlLookupService;
    private final UrlValidator urlValidator;
    private final Clock clock;

    @Autowired
    public RedirectService(UrlLookupService urlLookupService, UrlValidator urlValidator) {
        this(urlLookupService, urlValidator, Clock.systemUTC());
    }

    public RedirectService(UrlLookupService urlLookupService, UrlValidator urlValidator, Clock clock) {
        this.urlLookupService = urlLookupService;
        this.urlValidator = urlValidator;
        this.clock = clock;
    }

    public RedirectResult resolve(String shortCode) {
        if (shortCode == null || !SHORT_CODE_PATTERN.matcher(shortCode).matches()) {
            throw new ResourceNotFoundException("Short link not found");
        }

        ShortUrl shortUrl = urlLookupService.findByShortCode(shortCode)
                .orElseThrow(() -> new ResourceNotFoundException("Short link not found"));

        if (shortUrl.isDeleted() || !shortUrl.isActive()) {
            throw new LinkGoneException("This short link is no longer active");
        }

        Instant expiresAt = shortUrl.getExpiresAt();
        if (expiresAt != null && !expiresAt.isAfter(clock.instant())) {
            throw new LinkGoneException("This short link has expired");
        }

        URI targetUri = verifyDestination(shortUrl);
        return new RedirectResult(shortUrl.getId(), shortUrl.getShortCode(), targetUri, expiresAt);
    }

    private URI verifyDestination(ShortUrl shortUrl) {
        try {
            String verifiedUrl = urlValidator.validateAndNormalizeUrl(shortUrl.getOriginalUrl());
            return URI.create(verifiedUrl);
        } catch (ValidationException | IllegalArgumentException ex) {
            log.warn("Blocked redirect for shortCode='{}' due to unsafe or invalid destination",
                    shortUrl.getShortCode(), ex);
            throw new LinkGoneException("This short link destination is no longer valid");
        }
    }
}
