package com.uts.urlshortener.security;

import com.uts.urlshortener.entity.Role;
import com.uts.urlshortener.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Duration;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private JwtService jwtService;
    private JwtProperties properties;

    @BeforeEach
    void setUp() {
        properties = new JwtProperties();
        properties.setSecret("unit-test-jwt-secret-key-at-least-32-bytes-long");
        properties.setIssuer("url-shortener-unit-test");
        properties.setAccessTokenExpiration(Duration.ofMinutes(15));
        properties.setRefreshTokenExpiration(Duration.ofDays(7));
        jwtService = new JwtService(properties);
    }

    @Test
    void shouldGenerateAndValidateAccessTokenWithExpectedClaims() {
        User user = User.builder()
                .id(42L)
                .email("alice@example.com")
                .fullName("Alice")
                .passwordHash("hashed")
                .role(Role.USER)
                .build();

        String token = jwtService.generateAccessToken(user);
        Optional<Jwt> parsed = jwtService.parseAndValidate(token);

        assertThat(parsed).isPresent();
        Jwt jwt = parsed.get();
        assertThat(jwt.getSubject()).isEqualTo("alice@example.com");
        assertThat(jwt.getClaimAsString("iss")).isEqualTo("url-shortener-unit-test");
        assertThat(jwt.<Long>getClaim("uid")).isEqualTo(42L);
        assertThat(jwt.getClaimAsString("role")).isEqualTo("USER");
        assertThat(jwt.getId()).isNotBlank();
    }

    @Test
    void shouldRejectTamperedOrForeignSignedTokens() {
        User user = User.builder()
                .id(1L)
                .email("bob@example.com")
                .fullName("Bob")
                .passwordHash("hashed")
                .role(Role.USER)
                .build();

        String token = jwtService.generateAccessToken(user);
        String tampered = token.substring(0, token.length() - 4) + "xxxx";

        assertThat(jwtService.parseAndValidate(tampered)).isEmpty();
        assertThat(jwtService.parseAndValidate("   ")).isEmpty();

        JwtProperties otherProps = new JwtProperties();
        otherProps.setSecret("different-jwt-secret-key-at-least-32-bytes-long");
        otherProps.setIssuer("url-shortener-unit-test");
        JwtService otherService = new JwtService(otherProps);

        assertThat(otherService.parseAndValidate(token)).isEmpty();
    }

    @Test
    void shouldRejectSecretsShorterThan32Bytes() {
        JwtProperties weak = new JwtProperties();
        weak.setSecret("too-short");

        assertThatThrownBy(() -> new JwtService(weak))
                .isInstanceOf(IllegalStateException.class);
    }
}
