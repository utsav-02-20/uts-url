package com.uts.urlshortener.service;

import com.uts.urlshortener.config.UrlProperties;
import com.uts.urlshortener.dto.common.PagedResponse;
import com.uts.urlshortener.dto.url.UpdateUrlRequest;
import com.uts.urlshortener.dto.url.UrlDetailsResponse;
import com.uts.urlshortener.dto.url.UrlFilterRequest;
import com.uts.urlshortener.entity.ShortUrl;
import com.uts.urlshortener.exception.ResourceNotFoundException;
import com.uts.urlshortener.exception.ValidationException;
import com.uts.urlshortener.mapper.UrlMapper;
import com.uts.urlshortener.repository.ShortUrlRepository;
import com.uts.urlshortener.validation.ReservedAliasValidator;
import com.uts.urlshortener.validation.UrlNormalizationService;
import com.uts.urlshortener.validation.UrlValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UrlManagementServiceTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-12-24T12:00:00Z");

    @Mock
    private ShortUrlRepository shortUrlRepository;

    @Mock
    private CacheService cacheService;

    private UrlManagementService service;

    @BeforeEach
    void setUp() {
        Clock fixedClock = Clock.fixed(FIXED_NOW, ZoneOffset.UTC);
        UrlProperties properties = new UrlProperties();
        UrlValidator urlValidator = new UrlValidator(
                new UrlNormalizationService(),
                new ReservedAliasValidator(properties),
                properties,
                "https://sho.rt",
                fixedClock
        );
        service = new UrlManagementService(
                shortUrlRepository,
                new UrlMapper("https://sho.rt"),
                urlValidator,
                cacheService,
                fixedClock
        );
    }

    @Test
    void shouldEscapeLikeWildcardsAndMapExpiredFlagOnList() {
        ShortUrl expired = ShortUrl.builder()
                .id(1L)
                .shortCode("a_b")
                .originalUrl("https://example.com/100%off!deal")
                .active(true)
                .expiresAt(FIXED_NOW.minusSeconds(10))
                .createdAt(FIXED_NOW.minusSeconds(100))
                .updatedAt(FIXED_NOW.minusSeconds(50))
                .build();

        String expectedPattern = "%100!%off!!!_a!%%";
        when(shortUrlRepository.findAllByUserIdFiltered(eq(7L), eq(true), eq(expectedPattern), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(expired)));

        UrlFilterRequest filter = new UrlFilterRequest("  100%off!_a%  ", true, 1, 10, "clickCount", "asc");
        PagedResponse<UrlDetailsResponse> response = service.listUrls(7L, filter);

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(shortUrlRepository).findAllByUserIdFiltered(eq(7L), eq(true), eq(expectedPattern), pageableCaptor.capture());

        Pageable used = pageableCaptor.getValue();
        assertThat(used.getPageNumber()).isEqualTo(1);
        assertThat(used.getPageSize()).isEqualTo(10);
        assertThat(used.getSort()).isEqualTo(Sort.by(Sort.Direction.ASC, "clickCount"));

        assertThat(response.content()).hasSize(1);
        assertThat(response.content().getFirst().expired()).isTrue();
        assertThat(response.content().getFirst().shortUrl()).isEqualTo("https://sho.rt/a_b");
    }

    @Test
    void shouldRejectInvalidPaginationAndSortParameters() {
        assertThatThrownBy(() -> service.listUrls(1L, new UrlFilterRequest(null, null, -1, 10, null, null)))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> service.listUrls(1L, new UrlFilterRequest(null, null, 0, 101, null, null)))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> service.listUrls(1L, new UrlFilterRequest(null, null, 0, 10, "user.passwordHash", null)))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> service.listUrls(1L, new UrlFilterRequest(null, null, 0, 10, "createdAt", "sideways")))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void shouldRejectEmptyOrConflictingUpdateRequests() {
        assertThatThrownBy(() -> service.updateUrl(1L, 1L, new UpdateUrlRequest(null, null, null)))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> service.updateUrl(1L, 1L,
                new UpdateUrlRequest(null, FIXED_NOW.plusSeconds(3600), true)))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void shouldUpdateStatusAndClearExpirationAndSoftDelete() {
        ShortUrl link = ShortUrl.builder()
                .id(5L)
                .shortCode("AbC5555")
                .originalUrl("https://example.com")
                .active(true)
                .expiresAt(FIXED_NOW.plusSeconds(3600))
                .build();

        when(shortUrlRepository.findByIdAndUserIdAndDeletedFalse(5L, 1L)).thenReturn(Optional.of(link));
        when(shortUrlRepository.saveAndFlush(link)).thenReturn(link);

        UrlDetailsResponse updated = service.updateUrl(1L, 5L, new UpdateUrlRequest(false, null, true));
        assertThat(updated.active()).isFalse();
        assertThat(updated.expiresAt()).isNull();
        assertThat(updated.expired()).isFalse();

        service.deleteUrl(1L, 5L);
        assertThat(link.isDeleted()).isTrue();
        assertThat(link.isActive()).isFalse();
        assertThat(link.getDeletedAt()).isEqualTo(FIXED_NOW);
    }

    @Test
    void shouldReturnNotFoundWhenUserDoesNotOwnLink() {
        when(shortUrlRepository.findByIdAndUserIdAndDeletedFalse(99L, 2L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getUrlDetails(2L, 99L))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.deleteUrl(2L, 99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
