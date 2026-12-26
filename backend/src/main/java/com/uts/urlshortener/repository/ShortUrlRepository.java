package com.uts.urlshortener.repository;

import com.uts.urlshortener.entity.ShortUrl;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

/**
 * Spring Data JPA repository for {@link ShortUrl} entities.
 */
public interface ShortUrlRepository extends JpaRepository<ShortUrl, Long> {

    Optional<ShortUrl> findByShortCode(String shortCode);

    boolean existsByShortCode(String shortCode);

    Optional<ShortUrl> findByIdAndUserIdAndDeletedFalse(Long id, Long userId);

    Optional<ShortUrl> findByUserIdAndIdempotencyKey(Long userId, String idempotencyKey);

    Page<ShortUrl> findAllByUserIdAndDeletedFalse(Long userId, Pageable pageable);

    @Query("""
            SELECT s FROM ShortUrl s
            WHERE s.user.id = :userId
              AND s.deleted = false
              AND (:active IS NULL OR s.active = :active)
              AND (:searchPattern IS NULL
                   OR LOWER(s.shortCode) LIKE :searchPattern ESCAPE '!'
                   OR LOWER(s.originalUrl) LIKE :searchPattern ESCAPE '!')
            """)
    Page<ShortUrl> findAllByUserIdFiltered(
            @Param("userId") Long userId,
            @Param("active") Boolean active,
            @Param("searchPattern") String searchPattern,
            Pageable pageable
    );

    @Modifying
    @Query("UPDATE ShortUrl s SET s.clickCount = s.clickCount + 1 WHERE s.id = :shortUrlId")
    int incrementClickCount(@Param("shortUrlId") Long shortUrlId);
}
