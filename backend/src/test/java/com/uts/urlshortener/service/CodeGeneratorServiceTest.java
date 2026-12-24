package com.uts.urlshortener.service;

import com.uts.urlshortener.config.UrlProperties;
import com.uts.urlshortener.exception.DuplicateResourceException;
import com.uts.urlshortener.repository.ShortUrlRepository;
import com.uts.urlshortener.validation.ReservedAliasValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CodeGeneratorServiceTest {

    @Mock
    private ShortUrlRepository shortUrlRepository;

    private UrlProperties urlProperties;
    private ReservedAliasValidator reservedAliasValidator;
    private CodeGeneratorService service;

    @BeforeEach
    void setUp() {
        urlProperties = new UrlProperties();
        urlProperties.setShortCodeLength(7);
        urlProperties.setMaxGenerationAttempts(3);
        reservedAliasValidator = new ReservedAliasValidator(urlProperties);
        service = new CodeGeneratorService(urlProperties, shortUrlRepository, reservedAliasValidator);
    }

    @Test
    void shouldGenerateBase62CaseSensitiveCodesOfConfiguredLength() {
        Set<String> codes = new HashSet<>();
        boolean sawUpper = false;
        boolean sawLower = false;

        for (int i = 0; i < 200; i++) {
            String code = service.generateCode();
            assertThat(code).hasSize(7).matches("^[0-9a-zA-Z]{7}$");
            codes.add(code);
            sawUpper |= code.chars().anyMatch(Character::isUpperCase);
            sawLower |= code.chars().anyMatch(Character::isLowerCase);
        }

        assertThat(codes).hasSize(200);
        assertThat(sawUpper).isTrue();
        assertThat(sawLower).isTrue();
    }

    @Test
    void shouldRejectNonPositiveCodeLength() {
        assertThatThrownBy(() -> service.generateCode(0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRetryOnCollisionWhenGeneratingUniqueCode() {
        when(shortUrlRepository.existsByShortCode(anyString()))
                .thenReturn(true, true, false);

        String code = service.generateUniqueCode();

        assertThat(code).hasSize(7);
        verify(shortUrlRepository, org.mockito.Mockito.times(3)).existsByShortCode(anyString());
    }

    @Test
    void shouldThrowWhenUniqueCodeAttemptsAreExhausted() {
        when(shortUrlRepository.existsByShortCode(anyString())).thenReturn(true);

        assertThatThrownBy(() -> service.generateUniqueCode())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("3 attempts");
    }

    @Test
    void shouldRejectExistingCustomAliasBeforePersisting() {
        when(shortUrlRepository.existsByShortCode("takenAlias")).thenReturn(true);

        assertThatThrownBy(() -> service.executeWithUniqueCode("takenAlias", code -> "saved"))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("takenAlias");
    }

    @Test
    void shouldTranslateConcurrentCustomAliasConstraintViolationToDuplicateResourceException() {
        when(shortUrlRepository.existsByShortCode("raceAlias")).thenReturn(false);

        assertThatThrownBy(() -> service.executeWithUniqueCode("raceAlias", code -> {
            throw new DataIntegrityViolationException("Duplicate entry for key 'uk_short_urls_short_code'");
        }))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("raceAlias");
    }

    @Test
    void shouldRethrowUnrelatedDataIntegrityViolation() {
        when(shortUrlRepository.existsByShortCode("validAlias")).thenReturn(false);
        DataIntegrityViolationException unrelated =
                new DataIntegrityViolationException("Cannot add or update a child row: fk_short_urls_user");

        assertThatThrownBy(() -> service.executeWithUniqueCode("validAlias", code -> {
            throw unrelated;
        }))
                .isSameAs(unrelated);
    }

    @Test
    void shouldRetryGeneratedCodeOnConcurrentDatabaseCollision() {
        when(shortUrlRepository.existsByShortCode(anyString())).thenReturn(false);
        AtomicInteger attempts = new AtomicInteger();

        String savedCode = service.executeWithUniqueCode(null, code -> {
            if (attempts.incrementAndGet() < 3) {
                throw new DataIntegrityViolationException("Unique index violation uk_short_urls_short_code");
            }
            return code;
        });

        assertThat(savedCode).hasSize(7);
        assertThat(attempts.get()).isEqualTo(3);
    }

    @Test
    void shouldPersistAvailableCustomAliasWithoutRetrying() {
        when(shortUrlRepository.existsByShortCode("MyAlias")).thenReturn(false);

        String saved = service.executeWithUniqueCode("MyAlias", code -> "saved:" + code);

        assertThat(saved).isEqualTo("saved:MyAlias");
    }

    @Test
    void shouldFailFastOnExhaustedConcurrentCollisions() {
        when(shortUrlRepository.existsByShortCode(anyString())).thenReturn(false);

        assertThatThrownBy(() -> service.executeWithUniqueCode(null, code -> {
            throw new DataIntegrityViolationException("Unique index violation uk_short_urls_short_code");
        }))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("3 attempts");
    }

    @Test
    void shouldSkipReservedAliasesWithoutQueryingRepositoryWhenCodeMatchesReservedWord() {
        urlProperties.setShortCodeLength(3);
        ReservedAliasValidator customReserved = new ReservedAliasValidator(urlProperties) {
            @Override
            public boolean isReserved(String alias) {
                return true;
            }
        };
        CodeGeneratorService alwaysReservedService =
                new CodeGeneratorService(urlProperties, shortUrlRepository, customReserved);

        assertThatThrownBy(alwaysReservedService::generateUniqueCode)
                .isInstanceOf(IllegalStateException.class);
        verifyNoInteractions(shortUrlRepository);
    }
}
