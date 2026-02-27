package com.urlshortener.service;

import com.urlshortener.dto.AnalyticsResponse;
import com.urlshortener.dto.ShortenRequest;
import com.urlshortener.dto.ShortenResponse;
import com.urlshortener.entity.UrlMapping;
import com.urlshortener.exception.RateLimitException;
import com.urlshortener.exception.ShortCodeNotFoundException;
import com.urlshortener.repository.UrlMappingRepository;
import com.urlshortener.util.ShortCodeGenerator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class UrlShortenerService {

    private static final int MAX_COLLISION_RETRIES = 5;

    private final UrlMappingRepository repository;
    private final ShortCodeGenerator codeGenerator;
    private final RateLimiterService rateLimiterService;

    @Value("${app.base-url}")
    private String baseUrl;

    public UrlShortenerService(UrlMappingRepository repository,
                               ShortCodeGenerator codeGenerator,
                               RateLimiterService rateLimiterService) {
        this.repository = repository;
        this.codeGenerator = codeGenerator;
        this.rateLimiterService = rateLimiterService;
    }

    /**
     * Creates a new short URL.
     *
     * Collision handling:
     * With 62^7 ≈ 3.5T combinations, collisions are astronomically rare.
     * We still retry up to 5 times as a safety net. In practice, even at
     * 1 billion stored URLs, collision probability per attempt is ~0.00003%.
     *
     * @param request  DTO containing the original URL
     * @param clientIp IP address of the requester (for rate limiting)
     */
    @Transactional
    public ShortenResponse createShortUrl(ShortenRequest request, String clientIp) {

        // Rate limit check before any DB write
        if (!rateLimiterService.isAllowed(clientIp)) {
            throw new RateLimitException("Rate limit exceeded. Try again later.");
        }

        // Generate a unique short code with collision retry
        String shortCode = generateUniqueCode();

        UrlMapping mapping = new UrlMapping(shortCode, request.getOriginalUrl(), clientIp);
        repository.save(mapping);

        return new ShortenResponse(
            shortCode,
            baseUrl + "/" + shortCode,
            request.getOriginalUrl(),
            mapping.getCreatedAt()
        );
    }

    /**
     * Resolves a short code to its original URL and records the click.
     *
     * NOTE: incrementClickCount uses a direct SQL UPDATE (not load+save)
     * to handle concurrent clicks correctly without optimistic locking overhead.
     */
    @Transactional
    public String resolveAndTrack(String shortCode) {
        UrlMapping mapping = repository.findByShortCode(shortCode)
            .orElseThrow(() -> new ShortCodeNotFoundException("Short code not found: " + shortCode));

        repository.incrementClickCount(shortCode, LocalDateTime.now());

        return mapping.getOriginalUrl();
    }

    /**
     * Returns analytics for a given short code.
     * Read-only transaction — no need to acquire write locks.
     */
    @Transactional(readOnly = true)
    public AnalyticsResponse getAnalytics(String shortCode) {
        UrlMapping mapping = repository.findByShortCode(shortCode)
            .orElseThrow(() -> new ShortCodeNotFoundException("Short code not found: " + shortCode));

        return new AnalyticsResponse(
            shortCode,
            mapping.getOriginalUrl(),
            mapping.getClickCount(),
            mapping.getCreatedAt(),
            mapping.getLastAccessedAt()
        );
    }

    /**
     * Generates a short code guaranteed to be unique in the DB.
     * Retries on collision (extremely rare but handled defensively).
     */
    private String generateUniqueCode() {
        for (int attempt = 0; attempt < MAX_COLLISION_RETRIES; attempt++) {
            String code = codeGenerator.generate();
            if (!repository.existsByShortCode(code)) {
                return code;
            }
        }
        // If we hit this, something is very wrong (near-full DB or code gen issue)
        throw new IllegalStateException("Failed to generate unique short code after retries");
    }
}
