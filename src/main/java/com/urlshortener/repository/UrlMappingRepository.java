package com.urlshortener.repository;

import com.urlshortener.entity.UrlMapping;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public interface UrlMappingRepository extends JpaRepository<UrlMapping, Long> {

    Optional<UrlMapping> findByShortCode(String shortCode);

    boolean existsByShortCode(String shortCode);

    /**
     * Atomic increment of click_count using a direct UPDATE query.
     *
     * Why not load entity + save?
     * Under concurrent requests for the same shortCode, loading-then-saving
     * creates a race condition: two threads both read clickCount=5, both write 6
     * instead of 7. A direct UPDATE lets the DB handle the increment atomically.
     */
    @Modifying
    @Query("UPDATE UrlMapping u SET u.clickCount = u.clickCount + 1, " +
           "u.lastAccessedAt = :accessedAt WHERE u.shortCode = :shortCode")
    void incrementClickCount(@Param("shortCode") String shortCode,
                             @Param("accessedAt") LocalDateTime accessedAt);

    /** Used by rate limiter to count creations per IP in a time window */
    @Query("SELECT COUNT(u) FROM UrlMapping u WHERE u.creatorIp = :ip " +
           "AND u.createdAt >= :since")
    long countByCreatorIpSince(@Param("ip") String ip,
                               @Param("since") LocalDateTime since);
}
