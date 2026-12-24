package com.uts.urlshortener.validation;

import com.uts.urlshortener.config.UrlProperties;
import com.uts.urlshortener.exception.ValidationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReservedAliasValidatorTest {

    @ParameterizedTest
    @ValueSource(strings = {"api", "API", "Admin", "login", "REGISTER", "actuator", "health", "urls", "r"})
    void shouldRejectBuiltInReservedAliasesCaseInsensitively(String alias) {
        ReservedAliasValidator validator = new ReservedAliasValidator(new UrlProperties());

        assertThat(validator.isReserved(alias)).isTrue();
        assertThatThrownBy(() -> validator.validateNotReserved(alias))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("reserved");
    }

    @ParameterizedTest
    @ValueSource(strings = {"my-link", "Campaign2026", "api-guide", "docs_v2"})
    void shouldAllowNonReservedAliases(String alias) {
        ReservedAliasValidator validator = new ReservedAliasValidator(new UrlProperties());

        assertThat(validator.isReserved(alias)).isFalse();
        assertThatNoException().isThrownBy(() -> validator.validateNotReserved(alias));
    }

    @Test
    void shouldMergeConfiguredReservedAliases() {
        UrlProperties properties = new UrlProperties();
        properties.setReservedAliases(Set.of("  Billing ", "partner-portal"));
        ReservedAliasValidator validator = new ReservedAliasValidator(properties);

        assertThat(validator.isReserved("billing")).isTrue();
        assertThat(validator.isReserved("PARTNER-PORTAL")).isTrue();
        assertThat(validator.isReserved("promo")).isFalse();
    }
}
