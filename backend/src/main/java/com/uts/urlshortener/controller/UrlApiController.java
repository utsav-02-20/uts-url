package com.uts.urlshortener.controller;

import com.uts.urlshortener.dto.common.ApiResponse;
import com.uts.urlshortener.dto.common.PagedResponse;
import com.uts.urlshortener.dto.url.CreateUrlRequest;
import com.uts.urlshortener.dto.url.UpdateUrlRequest;
import com.uts.urlshortener.dto.url.UrlDetailsResponse;
import com.uts.urlshortener.dto.url.UrlFilterRequest;
import com.uts.urlshortener.dto.url.UrlResponse;
import com.uts.urlshortener.security.CustomUserPrincipal;
import com.uts.urlshortener.service.UrlManagementService;
import com.uts.urlshortener.service.UrlService;
import com.uts.urlshortener.service.UrlService.CreatedUrl;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Exposes authenticated URL creation and management endpoints.
 */
@RestController
@RequestMapping("/api/v1/urls")
@RequiredArgsConstructor
public class UrlApiController {

    private static final String IDEMPOTENCY_KEY_HEADER = "Idempotency-Key";
    private static final String IDEMPOTENT_REPLAY_HEADER = "Idempotent-Replay";

    private final UrlService urlService;
    private final UrlManagementService urlManagementService;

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

    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<UrlDetailsResponse>>> listUrls(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Boolean active,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false) String sortDir,
            @AuthenticationPrincipal CustomUserPrincipal principal
    ) {
        UrlFilterRequest filter = new UrlFilterRequest(search, active, page, size, sortBy, sortDir);
        PagedResponse<UrlDetailsResponse> response = urlManagementService.listUrls(principal.getId(), filter);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<UrlDetailsResponse>> getUrlDetails(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserPrincipal principal
    ) {
        UrlDetailsResponse response = urlManagementService.getUrlDetails(principal.getId(), id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<ApiResponse<UrlDetailsResponse>> updateUrl(
            @PathVariable Long id,
            @Valid @RequestBody UpdateUrlRequest request,
            @AuthenticationPrincipal CustomUserPrincipal principal
    ) {
        UrlDetailsResponse response = urlManagementService.updateUrl(principal.getId(), id, request);
        return ResponseEntity.ok(ApiResponse.success("Short URL updated successfully", response));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteUrl(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserPrincipal principal
    ) {
        urlManagementService.deleteUrl(principal.getId(), id);
        return ResponseEntity.ok(ApiResponse.success("Short URL deleted successfully", null));
    }
}
