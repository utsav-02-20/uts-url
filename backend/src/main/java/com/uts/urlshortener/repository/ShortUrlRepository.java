package com.uts.urlshortener.repository;

import com.uts.urlshortener.entity.ShortUrl;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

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
}
