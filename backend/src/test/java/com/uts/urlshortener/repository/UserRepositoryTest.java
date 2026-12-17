package com.uts.urlshortener.repository;

import com.uts.urlshortener.config.JpaAuditingConfig;
import com.uts.urlshortener.entity.Role;
import com.uts.urlshortener.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Import(JpaAuditingConfig.class)
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Test
    void shouldSaveAndFindUserByEmailIgnoreCase() {
        User user = User.builder()
                .email("Alice@Example.com")
                .passwordHash("hashed-password")
                .fullName("Alice")
                .role(Role.USER)
                .build();

        User saved = userRepository.saveAndFlush(user);

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getUpdatedAt()).isNotNull();
        assertThat(userRepository.existsByEmailIgnoreCase("alice@example.com")).isTrue();
        assertThat(userRepository.findByEmailIgnoreCase("ALICE@example.com"))
                .isPresent()
                .get()
                .extracting(User::getFullName)
                .isEqualTo("Alice");
    }

    @Test
    void shouldEnforceUniqueEmailConstraint() {
        User first = User.builder()
                .email("duplicate@example.com")
                .passwordHash("hash1")
                .fullName("First")
                .build();
        userRepository.saveAndFlush(first);

        User second = User.builder()
                .email("duplicate@example.com")
                .passwordHash("hash2")
                .fullName("Second")
                .build();

        assertThatThrownBy(() -> userRepository.saveAndFlush(second))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
