package com.uts.urlshortener.repository;

import com.uts.urlshortener.config.JpaAuditingConfig;
import com.uts.urlshortener.entity.ShortUrl;
import com.uts.urlshortener.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Import(JpaAuditingConfig.class)
class ShortUrlRepositoryTest {

    @Autowired
    private ShortUrlRepository shortUrlRepository;

    @Autowired
    private UserRepository userRepository;

    private User persistUser(String email) {
        return userRepository.saveAndFlush(User.builder()
                .email(email)
                .passwordHash("hashed-password")
                .fullName("Test User")
                .build());
    }

    @Test
    void shouldPersistShortUrlWithOwnerAndDistinguishCaseSensitiveCodes() {
        User owner = persistUser("owner@example.com");

        ShortUrl upper = shortUrlRepository.saveAndFlush(ShortUrl.builder()
                .shortCode("AbC123")
                .originalUrl("https://example.com/upper")
                .user(owner)
                .build());

        ShortUrl lower = shortUrlRepository.saveAndFlush(ShortUrl.builder()
                .shortCode("abc123")
                .originalUrl("https://example.com/lower")
                .user(owner)
                .build());

        assertThat(upper.getId()).isNotNull();
        assertThat(lower.getId()).isNotNull();
        assertThat(shortUrlRepository.findByShortCode("AbC123"))
                .isPresent()
                .get()
                .extracting(ShortUrl::getOriginalUrl)
                .isEqualTo("https://example.com/upper");
        assertThat(shortUrlRepository.findByShortCode("abc123"))
                .isPresent()
                .get()
                .extracting(ShortUrl::getOriginalUrl)
                .isEqualTo("https://example.com/lower");
    }

    @Test
    void shouldEnforceUniqueShortCodeConstraint() {
        User owner = persistUser("unique-code@example.com");

        shortUrlRepository.saveAndFlush(ShortUrl.builder()
                .shortCode("XyZ789")
                .originalUrl("https://example.com/1")
                .user(owner)
                .build());

        ShortUrl duplicate = ShortUrl.builder()
                .shortCode("XyZ789")
                .originalUrl("https://example.com/2")
                .user(owner)
                .build();

        assertThatThrownBy(() -> shortUrlRepository.saveAndFlush(duplicate))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldScopeNonDeletedLinksToOwner() {
        User owner = persistUser("scope-owner@example.com");
        User other = persistUser("scope-other@example.com");

        ShortUrl active = shortUrlRepository.saveAndFlush(ShortUrl.builder()
                .shortCode("Own111")
                .originalUrl("https://example.com/active")
                .user(owner)
                .build());

        shortUrlRepository.saveAndFlush(ShortUrl.builder()
                .shortCode("Del222")
                .originalUrl("https://example.com/deleted")
                .deleted(true)
                .user(owner)
                .build());

        Page<ShortUrl> ownerPage = shortUrlRepository.findAllByUserIdAndDeletedFalse(
                owner.getId(),
                PageRequest.of(0, 10)
        );

        assertThat(ownerPage.getTotalElements()).isEqualTo(1);
        assertThat(ownerPage.getContent().getFirst().getShortCode()).isEqualTo("Own111");
        assertThat(shortUrlRepository.findByIdAndUserIdAndDeletedFalse(active.getId(), owner.getId())).isPresent();
        assertThat(shortUrlRepository.findByIdAndUserIdAndDeletedFalse(active.getId(), other.getId())).isEmpty();
    }
}
