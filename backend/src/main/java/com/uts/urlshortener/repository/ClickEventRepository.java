package com.uts.urlshortener.repository;

import com.uts.urlshortener.entity.ClickEvent;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

/**
 * Spring Data JPA repository and aggregation queries for {@link ClickEvent} records.
 */
public interface ClickEventRepository extends JpaRepository<ClickEvent, Long> {

    long countByShortUrlIdAndClickedAtBetween(Long shortUrlId, Instant from, Instant to);

    @Query("""
            SELECT c.clickedAt FROM ClickEvent c
            WHERE c.shortUrl.id = :shortUrlId
              AND c.clickedAt BETWEEN :from AND :to
            ORDER BY c.clickedAt ASC
            """)
    List<Instant> findTimestampsInRange(
            @Param("shortUrlId") Long shortUrlId,
            @Param("from") Instant from,
            @Param("to") Instant to
    );

    @Query("""
            SELECT COALESCE(c.referrerDomain, 'Direct'), COUNT(c)
            FROM ClickEvent c
            WHERE c.shortUrl.id = :shortUrlId
              AND c.clickedAt BETWEEN :from AND :to
            GROUP BY COALESCE(c.referrerDomain, 'Direct')
            ORDER BY COUNT(c) DESC
            """)
    List<Object[]> countByReferrerDomain(
            @Param("shortUrlId") Long shortUrlId,
            @Param("from") Instant from,
            @Param("to") Instant to,
            Pageable pageable
    );

    @Query("""
            SELECT c.browser, COUNT(c)
            FROM ClickEvent c
            WHERE c.shortUrl.id = :shortUrlId
              AND c.clickedAt BETWEEN :from AND :to
            GROUP BY c.browser
            ORDER BY COUNT(c) DESC
            """)
    List<Object[]> countByBrowser(
            @Param("shortUrlId") Long shortUrlId,
            @Param("from") Instant from,
            @Param("to") Instant to
    );

    @Query("""
            SELECT c.deviceType, COUNT(c)
            FROM ClickEvent c
            WHERE c.shortUrl.id = :shortUrlId
              AND c.clickedAt BETWEEN :from AND :to
            GROUP BY c.deviceType
            ORDER BY COUNT(c) DESC
            """)
    List<Object[]> countByDeviceType(
            @Param("shortUrlId") Long shortUrlId,
            @Param("from") Instant from,
            @Param("to") Instant to
    );
}
