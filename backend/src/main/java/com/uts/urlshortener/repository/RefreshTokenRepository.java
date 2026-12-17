package com.uts.urlshortener.repository;

import com.uts.urlshortener.entity.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

/**
 * Spring Data JPA repository for {@link RefreshToken} entities.
 */
public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update RefreshToken rt
               set rt.revoked = true,
                   rt.revokedAt = :now
             where rt.user.id = :userId
               and rt.revoked = false
            """)
    int revokeAllActiveByUserId(@Param("userId") Long userId, @Param("now") Instant now);
}
