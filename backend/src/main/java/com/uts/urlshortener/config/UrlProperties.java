package com.uts.urlshortener.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.util.HashSet;
import java.util.Set;

/**
 * Configuration properties governing URL validation, aliases, expiration, and short-code generation.
 */
@Getter
@Setter
@Validated
@ConfigurationProperties(prefix = "app.url")
public class UrlProperties {

    @Min(4)
    @Max(32)
    private int shortCodeLength = 7;

    @Min(1)
    @Max(50)
    private int maxGenerationAttempts = 10;

    @Min(1)
    @Max(32)
    private int customAliasMinLength = 3;

    @Min(1)
    @Max(32)
    private int customAliasMaxLength = 32;

    @Min(16)
    @Max(8192)
    private int maxOriginalUrlLength = 2048;

    @NotNull
    private Duration maxExpiration = Duration.ofDays(1825);

    private Set<String> reservedAliases = new HashSet<>();
}
