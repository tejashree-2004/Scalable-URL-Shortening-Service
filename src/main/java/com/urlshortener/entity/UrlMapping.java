package com.urlshortener.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Core entity representing a shortened URL.
 *
 * DB Design Notes:
 * - short_code is indexed (UNIQUE) for O(1) lookup on redirect — the hot path.
 * - original_url is VARCHAR2(2000) to handle long URLs.
 * - click_count uses optimistic update (increment via JPQL) to avoid full entity loads.
 * - created_at is set once at creation and never updated.
 * - ip_address is stored for audit; in production you'd encrypt or hash it (GDPR).
 */
@Entity
@Table(
    name = "URL_MAPPINGS",
    indexes = {
        // Primary lookup index — every redirect hits this
        @Index(name = "IDX_SHORT_CODE", columnList = "short_code", unique = true)
    }
)
@Getter
@Setter
@NoArgsConstructor
public class UrlMapping {
@Id
@GeneratedValue(strategy = GenerationType.IDENTITY)
private Long id;
    // allocationSize = 50: Hibernate pre-allocates 50 IDs per round-trip, reducing DB calls
    

    @Column(name = "short_code", nullable = false, unique = true, length = 8)
    private String shortCode;

    @Column(name = "original_url", nullable = false, length = 2000)
    private String originalUrl;

    /**
     * Incremented on every redirect.
     * NOTE: We use a dedicated JPQL UPDATE query rather than loading the entity
     * to avoid race conditions under high concurrency.
     */
    @Column(name = "click_count", nullable = false)
    private Long clickCount = 0L;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "last_accessed_at")
    private LocalDateTime lastAccessedAt;

    /** Stored for rate limiting — never expose in API responses */
    @Column(name = "creator_ip", length = 45) // 45 chars supports IPv6
    private String creatorIp;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    public UrlMapping(String shortCode, String originalUrl, String creatorIp) {
        this.shortCode = shortCode;
        this.originalUrl = originalUrl;
        this.creatorIp = creatorIp;
    }
}
