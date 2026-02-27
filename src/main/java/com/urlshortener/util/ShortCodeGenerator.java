package com.urlshortener.util;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;

/**
 * Thread-safe short code generator using Base62 encoding.
 *
 * Design decisions:
 * 1. Base62 alphabet (a-z, A-Z, 0-9) gives 62^7 ≈ 3.5 trillion combinations
 *    with 7-character codes — more than enough for massive scale.
 *
 * 2. SecureRandom is thread-safe (unlike java.util.Random) and uses
 *    a cryptographically strong algorithm to minimize collision probability.
 *
 * 3. We use nextInt() per character rather than generating a large number
 *    and base-converting — simpler and avoids bias from modulo distribution.
 *
 * 4. Collision handling is done at the service layer (retry loop), not here.
 *    Keeping generation and persistence separate follows SRP.
 *
 * Scalability note:
 * - For distributed systems, consider Snowflake IDs or a distributed counter
 *   (e.g., Redis INCR) to avoid any collision probability entirely.
 */
@Component
public class ShortCodeGenerator {

    private static final String ALPHABET = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final int CODE_LENGTH = 7;

    /**
     * SecureRandom is thread-safe — its internal state is synchronized.
     * This single instance is safe to share across all threads.
     */
    private final SecureRandom random = new SecureRandom();

    /**
     * Generates a random 7-character Base62 short code.
     * Expected collision probability ≈ 1 in 3.5 trillion per call.
     */
    public String generate() {
        StringBuilder sb = new StringBuilder(CODE_LENGTH);
        for (int i = 0; i < CODE_LENGTH; i++) {
            sb.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }
}
