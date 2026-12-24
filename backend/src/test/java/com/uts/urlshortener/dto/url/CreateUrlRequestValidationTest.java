package com.uts.urlshortener.dto.url;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class CreateUrlRequestValidationTest {

    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        validatorFactory.close();
    }

    @Test
    void shouldAcceptValidRequestWithOptionalFields() {
        CreateUrlRequest request = new CreateUrlRequest(
                "https://example.com/article",
                "my-article",
                Instant.now().plusSeconds(3600)
        );
        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    void shouldAcceptRequestWithoutAliasAndExpiration() {
        CreateUrlRequest request = new CreateUrlRequest("https://example.com", null, null);
        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    void shouldRejectBlankUrlOversizedAliasAndPastExpiration() {
        CreateUrlRequest request = new CreateUrlRequest(
                "   ",
                "a".repeat(33),
                Instant.now().minusSeconds(60)
        );

        Set<ConstraintViolation<CreateUrlRequest>> violations = validator.validate(request);
        assertThat(violations)
                .extracting(v -> v.getPropertyPath().toString())
                .containsExactlyInAnyOrder("originalUrl", "customAlias", "expiresAt");
    }
}
