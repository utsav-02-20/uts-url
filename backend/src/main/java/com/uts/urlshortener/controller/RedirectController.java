package com.uts.urlshortener.controller;

import com.uts.urlshortener.dto.analytics.ClickEventData;
import com.uts.urlshortener.dto.redirect.RedirectResult;
import com.uts.urlshortener.service.ClickEventProcessor;
import com.uts.urlshortener.service.RedirectService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

/**
 * Handles public root-level HTTP 302 short-link redirects separately from management APIs,
 * emitting click metadata asynchronously to a {@link ClickEventProcessor}.
 */
@RestController
@RequiredArgsConstructor
public class RedirectController {

    private final RedirectService redirectService;
    private final ClickEventProcessor clickEventProcessor;

    @GetMapping("/{shortCode:[A-Za-z0-9_-]{1,32}}")
    public ResponseEntity<Void> redirect(
            @PathVariable String shortCode,
            HttpServletRequest request
    ) {
        RedirectResult result = redirectService.resolve(shortCode);

        clickEventProcessor.submit(new ClickEventData(
                result.shortUrlId(),
                result.shortCode(),
                Instant.now(),
                request.getHeader(HttpHeaders.REFERER),
                request.getHeader(HttpHeaders.USER_AGENT),
                request.getRemoteAddr()
        ));

        return ResponseEntity
                .status(HttpStatus.FOUND)
                .cacheControl(CacheControl.noStore())
                .location(result.targetUri())
                .build();
    }
}
