package com.uts.urlshortener.repository;

import com.uts.urlshortener.config.JpaAuditingConfig;
import com.uts.urlshortener.entity.RefreshToken;
import com.uts.urlshortener.entity.User;
import com.uts.urlshortener.util.TokenHashUtil;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Import(JpaAuditingConfig.class)
class RefreshTokenRepositoryTest {

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private UserRepository userRepository;

    @Test
    void shouldPersistLookupAndRevokeAllActiveTokensForUser() {
        User user = userRepository.saveAndFlush(User.builder()
                .email("tokens@example.com")
                .passwordHash("hashed")
                .fullName("Token User")
                .build());

        String hash1 = TokenHashUtil.sha256Hex("raw-token-1");
        String hash2 = TokenHashUtil.sha256Hex("raw-token-2");

        refreshTokenRepository.saveAndFlush(RefreshToken.builder()
                .tokenHash(hash1)
                .user(user)
                .expiresAt(Instant.now().plus(7, ChronoUnit.DAYS))
                .build());

        refreshTokenRepository.saveAndFlush(RefreshToken.builder()
                .tokenHash(hash2)
                .user(user)
                .expiresAt(Instant.now().plus(7, ChronoUnit.DAYS))
                .build());

        assertThat(refreshTokenRepository.findByTokenHash(hash1)).isPresent();

        int updated = refreshTokenRepository.revokeAllActiveByUserId(user.getId(), Instant.now());
        assertThat(updated).isEqualTo(2);
        assertThat(refreshTokenRepository.findByTokenHash(hash1).orElseThrow().isRevoked()).isTrue();
        assertThat(refreshTokenRepository.findByTokenHash(hash2).orElseThrow().isRevoked()).isTrue();
    }
}
