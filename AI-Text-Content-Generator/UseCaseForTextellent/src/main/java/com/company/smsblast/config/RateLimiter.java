package com.company.smsblast.config;

import com.company.smsblast.exception.RateLimitExceededException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Simple in-memory rate limiter using sliding window algorithm.
 * <p>
 * Implements per-IP rate limiting with configurable requests per minute.
 * This is a simple implementation suitable for single-instance deployments.
 * For distributed deployments, consider using Redis-based rate limiting.
 * </p>
 * <p>
 * Requirements: 13.9, 13.10
 * </p>
 */
@Component
public class RateLimiter {

    private static final Logger log = LoggerFactory.getLogger(RateLimiter.class);

    private final int requestsPerMinute;
    private final Map<String, WindowState> ipWindows = new ConcurrentHashMap<>();

    public RateLimiter(@Value("${rate-limit.requests-per-minute:10}") int requestsPerMinute) {
        this.requestsPerMinute = requestsPerMinute;
        log.info("Rate limiter initialized: {} requests per minute per IP", requestsPerMinute);
    }

    /**
     * Check if request is allowed for the given IP address.
     * Uses a simple sliding window counter algorithm.
     *
     * @param ipAddress client IP address
     * @throws RateLimitExceededException if rate limit is exceeded
     */
    public void checkRateLimit(String ipAddress) {
        long now = System.currentTimeMillis();
        long windowStart = now - 60_000; // 1 minute window

        WindowState state = ipWindows.compute(ipAddress, (ip, existing) -> {
            if (existing == null || existing.windowStart < windowStart) {
                // Start a new window
                return new WindowState(now, new AtomicInteger(1));
            } else {
                // Within current window
                existing.requestCount.incrementAndGet();
                return existing;
            }
        });

        int count = state.requestCount.get();
        if (count > requestsPerMinute) {
            long retryAfterSeconds = Math.max(1, (state.windowStart + 60_000 - now) / 1000);
            log.warn("Rate limit exceeded for IP {}: {} requests in window", ipAddress, count);
            throw new RateLimitExceededException(
                    "Rate limit exceeded. Maximum " + requestsPerMinute + " requests per minute.",
                    retryAfterSeconds);
        }

        log.debug("Rate limit check passed for IP {}: {} of {} requests", ipAddress, count, requestsPerMinute);
    }

    /**
     * Clean up stale entries from the cache.
     * Should be called periodically by a scheduled task.
     */
    public void cleanup() {
        long threshold = System.currentTimeMillis() - 120_000; // 2 minutes
        ipWindows.entrySet().removeIf(entry -> entry.getValue().windowStart < threshold);
    }

    /**
     * Internal class to track window state per IP.
     */
    private static class WindowState {
        final long windowStart;
        final AtomicInteger requestCount;

        WindowState(long windowStart, AtomicInteger requestCount) {
            this.windowStart = windowStart;
            this.requestCount = requestCount;
        }
    }
}
