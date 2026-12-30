package com.uts.urlshortener.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * Configuration properties for Redis short-code cache-aside behavior.
 */
@Getter
@Setter
@Validated
@ConfigurationProperties(prefix = "app.cache")
public class CacheProperties {

    private boolean enabled = true;

    @NotBlank
    private String keyPrefix = "url:code:";

    @NotNull
    private Duration defaultTtl = Duration.ofHours(1);

    @NotNull
    private Duration negativeTtl = Duration.ofSeconds(60);
}
