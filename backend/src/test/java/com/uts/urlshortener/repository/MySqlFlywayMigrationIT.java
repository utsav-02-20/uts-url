package com.uts.urlshortener.repository;

import com.uts.urlshortener.entity.ShortUrl;
import com.uts.urlshortener.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies Flyway V1 schema migration and Hibernate validation against MySQL 8
 * whenever Docker is available.
 */
@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
class MySqlFlywayMigrationIT {

    @Container
    @ServiceConnection
    static MySQLContainer mysql = new MySQLContainer("mysql:8.4");

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ShortUrlRepository shortUrlRepository;

    @Test
    void shouldApplyMigrationsAndPersistCaseSensitiveShortCodes() {
        User owner = userRepository.save(User.builder()
                .email("mysql-it@example.com")
                .passwordHash("hashed")
                .fullName("MySQL IT")
                .build());

        shortUrlRepository.save(ShortUrl.builder()
                .shortCode("CaseA1")
                .originalUrl("https://example.com/a")
                .user(owner)
                .build());

        shortUrlRepository.save(ShortUrl.builder()
                .shortCode("casea1")
                .originalUrl("https://example.com/b")
                .user(owner)
                .build());

        assertThat(shortUrlRepository.findByShortCode("CaseA1")).isPresent();
        assertThat(shortUrlRepository.findByShortCode("casea1")).isPresent();
    }
}
