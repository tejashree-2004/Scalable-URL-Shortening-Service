package com.urlshortener.service;

import com.urlshortener.repository.UrlMappingRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * Rate limiter that prevents abuse of the URL creation endpoint.
 *
 * Current approach: DB-backed rate limiting.
 * - Counts rows in URL_MAPPINGS for the given IP within the time window.
 * - Simple, no external dependencies, works across restarts.
 *
 * Production upgrade path:
 * - Replace with Redis-backed sliding window counter:
 *   INCR ip:{ip}  -> TTL set on first call -> check count
 * - Redis approach is O(1) and doesn't hit the main DB.
 * - Can also use the Token Bucket algorithm for smoother rate limiting.
 *
 * Why not in-memory (ConcurrentHashMap)?
 * - State is lost on restart.
 * - Doesn't work in a multi-instance deployment (each pod has its own map).
 * - DB or Redis both handle multi-node correctly.
 */
@Service
public class RateLimiterService {

    private final UrlMappingRepository repository;

    @Value("${app.rate-limit.max-requests}")
    private int maxRequests;

    @Value("${app.rate-limit.window-minutes}")
    private int windowMinutes;

    public RateLimiterService(UrlMappingRepository repository) {
        this.repository = repository;
    }

    /**
     * Returns true if the IP is within the allowed rate limit.
     */
    public boolean isAllowed(String ip) {
        LocalDateTime windowStart = LocalDateTime.now().minusMinutes(windowMinutes);
        long count = repository.countByCreatorIpSince(ip, windowStart);
        return count < maxRequests;
    }
}
