package com.vnova.core.turn.service;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Token bucket rate limiter for TTS synthesis calls.
 * Enforces per-session rate limits to prevent abuse and manage resource usage.
 */
@Component
public class TtsRateLimiter {

    private static final Logger log = LoggerFactory.getLogger(TtsRateLimiter.class);

    private final int maxCallsPerMinute;
    private final long refillIntervalMs;
    private final ConcurrentMap<String, SessionBucket> sessionBuckets = new ConcurrentHashMap<>();

    public TtsRateLimiter(
            @Value("${vnova.tts.rate-limit.max-calls-per-minute:60}") int maxCallsPerMinute,
            @Value("${vnova.tts.rate-limit.refill-interval-ms:1000}") long refillIntervalMs
    ) {
        this.maxCallsPerMinute = maxCallsPerMinute;
        this.refillIntervalMs = refillIntervalMs;
        log.info("TTS Rate Limiter initialized | max_calls_per_minute={} | refill_interval_ms={}", 
                maxCallsPerMinute, refillIntervalMs);
    }

    /**
     * Attempts to acquire a token from the bucket for the given session.
     * Returns true if token acquired (within rate limit), false if rate limit exceeded.
     */
    public boolean allowRequest(String sessionId) {
        SessionBucket bucket = sessionBuckets.computeIfAbsent(sessionId, k -> 
            new SessionBucket(maxCallsPerMinute)
        );
        
        boolean allowed = bucket.tryConsume();
        
        if (!allowed) {
            log.warn("TTS rate limit exceeded | session={} | remaining_wait_ms={}", 
                    sessionId, bucket.getMillisUntilRefill());
        }
        
        return allowed;
    }

    /**
     * Gets the current token count for a session (for monitoring/debugging).
     */
    public int getAvailableTokens(String sessionId) {
        SessionBucket bucket = sessionBuckets.get(sessionId);
        return bucket != null ? bucket.getAvailableTokens() : maxCallsPerMinute;
    }

    /**
     * Inner class representing a token bucket for a session.
     */
    private class SessionBucket {
        private final int capacity;
        private final AtomicInteger tokens;
        private final AtomicLong lastRefillTime;

        SessionBucket(int capacity) {
            this.capacity = capacity;
            this.tokens = new AtomicInteger(capacity);
            this.lastRefillTime = new AtomicLong(System.currentTimeMillis());
        }

        synchronized boolean tryConsume() {
            refillIfNeeded();
            
            if (tokens.get() > 0) {
                tokens.decrementAndGet();
                return true;
            }
            return false;
        }

        synchronized void refillIfNeeded() {
            long now = System.currentTimeMillis();
            long timeSinceLastRefill = now - lastRefillTime.get();
            
            if (timeSinceLastRefill >= refillIntervalMs) {
                // Refill proportional to elapsed time
                int tokensToAdd = (int) ((timeSinceLastRefill / (double) refillIntervalMs) * capacity);
                tokensToAdd = Math.min(tokensToAdd, capacity);
                
                int newTokenCount = Math.min(tokens.get() + tokensToAdd, capacity);
                tokens.set(newTokenCount);
                lastRefillTime.set(now);
            }
        }

        int getAvailableTokens() {
            refillIfNeeded();
            return tokens.get();
        }

        long getMillisUntilRefill() {
            long timeSinceLastRefill = System.currentTimeMillis() - lastRefillTime.get();
            return Math.max(0, refillIntervalMs - timeSinceLastRefill);
        }
    }
}
