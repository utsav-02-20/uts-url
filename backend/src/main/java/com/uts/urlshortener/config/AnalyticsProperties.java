package com.uts.urlshortener.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Configuration properties for privacy-aware click capture and bounded asynchronous processing.
 */
@Getter
@Setter
@Validated
@ConfigurationProperties(prefix = "app.analytics")
public class AnalyticsProperties {

    private boolean enabled = true;

    @NotBlank
    private String ipHashSalt = "dev-only-analytics-salt-change-in-production";

    @Min(1)
    private int corePoolSize = 2;

    @Min(1)
    private int maxPoolSize = 4;

    @Min(1)
    private int queueCapacity = 1000;

    @Min(1)
    private int maxRetryAttempts = 3;

    @Min(0)
    private long retryBackoffMs = 100;
}
