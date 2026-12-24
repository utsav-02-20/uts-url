package com.uts.urlshortener.controller;

import com.uts.urlshortener.dto.redirect.RedirectResult;
import com.uts.urlshortener.service.RedirectService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/**
 * Handles public root-level HTTP 302 short-link redirects separately from management APIs.
 */
@RestController
@RequiredArgsConstructor
public class RedirectController {

    private final RedirectService redirectService;

    @GetMapping("/{shortCode:[A-Za-z0-9_-]{1,32}}")
    public ResponseEntity<Void> redirect(@PathVariable String shortCode) {
        RedirectResult result = redirectService.resolve(shortCode);
        return ResponseEntity
                .status(HttpStatus.FOUND)
                .cacheControl(CacheControl.noStore())
                .location(result.targetUri())
                .build();
    }
}
