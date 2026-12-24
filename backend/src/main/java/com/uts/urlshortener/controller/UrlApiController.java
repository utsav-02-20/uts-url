package com.uts.urlshortener.controller;

import com.uts.urlshortener.dto.common.ApiResponse;
import com.uts.urlshortener.dto.url.CreateUrlRequest;
import com.uts.urlshortener.dto.url.UrlResponse;
import com.uts.urlshortener.security.CustomUserPrincipal;
import com.uts.urlshortener.service.UrlService;
import com.uts.urlshortener.service.UrlService.CreatedUrl;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Exposes authenticated URL shortening endpoints.
 */
@RestController
@RequestMapping("/api/v1/urls")
@RequiredArgsConstructor
public class UrlApiController {

    private static final String IDEMPOTENCY_KEY_HEADER = "Idempotency-Key";
    private static final String IDEMPOTENT_REPLAY_HEADER = "Idempotent-Replay";

    private final UrlService urlService;

    @PostMapping
    public ResponseEntity<ApiResponse<UrlResponse>> createShortUrl(
            @Valid @RequestBody CreateUrlRequest request,
            @RequestHeader(value = IDEMPOTENCY_KEY_HEADER, required = false) String idempotencyKey,
            @AuthenticationPrincipal CustomUserPrincipal principal
    ) {
        CreatedUrl created = urlService.createShortUrl(request, principal.getId(), idempotencyKey);
        if (created.replayed()) {
            return ResponseEntity.ok()
                    .header(IDEMPOTENT_REPLAY_HEADER, "true")
                    .body(ApiResponse.success("Short URL retrieved from idempotency key", created.response()));
        }
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success("Short URL created successfully", created.response()));
    }
}
