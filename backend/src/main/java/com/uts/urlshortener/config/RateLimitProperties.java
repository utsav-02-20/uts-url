package com.uts.urlshortener.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * Configuration properties governing IP-based and user-based API rate limiting.
 */
@Getter
@Setter
@Validated
@ConfigurationProperties(prefix = "app.rate-limit")
public class RateLimitProperties {

    private boolean enabled = true;

    @NotNull
    private Duration window = Duration.ofMinutes(1);

    @Min(1)
    private long ipRequestsPerWindow = 120;

    @Min(1)
    private long authRequestsPerWindow = 20;

    @Min(1)
    private long userRequestsPerWindow = 60;
}
