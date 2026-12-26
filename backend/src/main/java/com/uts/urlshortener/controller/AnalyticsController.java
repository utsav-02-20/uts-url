package com.uts.urlshortener.controller;

import com.uts.urlshortener.dto.analytics.AnalyticsResponse;
import com.uts.urlshortener.dto.common.ApiResponse;
import com.uts.urlshortener.security.CustomUserPrincipal;
import com.uts.urlshortener.service.AnalyticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

/**
 * Exposes owner-scoped analytics endpoints for individual shortened URLs.
 */
@RestController
@RequestMapping("/api/v1/urls/{id}/analytics")
@RequiredArgsConstructor
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    @GetMapping
    public ResponseEntity<ApiResponse<AnalyticsResponse>> getUrlAnalytics(
            @PathVariable Long id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @AuthenticationPrincipal CustomUserPrincipal principal
    ) {
        AnalyticsResponse response = analyticsService.getAnalytics(principal.getId(), id, from, to);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
