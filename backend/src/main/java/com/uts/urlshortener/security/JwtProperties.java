package com.uts.urlshortener.security;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * Configuration properties for JWT access tokens and refresh tokens.
 */
@Getter
@Setter
@Validated
@ConfigurationProperties(prefix = "app.security.jwt")
public class JwtProperties {

    @NotBlank
    private String secret;

    @NotBlank
    private String issuer = "url-shortener";

    @NotNull
    private Duration accessTokenExpiration = Duration.ofMinutes(15);

    @NotNull
    private Duration refreshTokenExpiration = Duration.ofDays(7);
}
