package com.vnova.core.memory.config;

import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * Centralized configuration properties for session memory TTL policy.
 *
 * <p>
 * Binds to the {@code memory.session} prefix in {@code application.yml}.
 * The sliding-window expiration strategy resets the TTL countdown on every
 * valid session interaction (based on {@code lastActiveAt}).
 *
 * <p>
 * Future extension point: add a {@code Map<String, Integer>} for
 * per-tenant TTL overrides without changing the public API.
 */
@ConfigurationProperties(prefix = "memory.session")
@Validated
public class SessionMemoryProperties {

    /**
     * Session inactivity timeout in minutes. Sessions with no interaction
     * within this window are eligible for cleanup.
     * Must be at least 1 minute.
     */
    @Min(value = 1, message = "memory.session.ttl-minutes must be greater than zero")
    private int ttlMinutes = 15;

    /**
     * How often (in minutes) the background cleanup task should run
     * to purge expired sessions.
     */
    @Min(value = 1, message = "memory.session.cleanup-rate-minutes must be greater than zero")
    private int cleanupRateMinutes = 5;

    // ── Getters & Setters ──

    public int getTtlMinutes() {
        return ttlMinutes;
    }

    public void setTtlMinutes(int ttlMinutes) {
        this.ttlMinutes = ttlMinutes;
    }

    public int getCleanupRateMinutes() {
        return cleanupRateMinutes;
    }

    public void setCleanupRateMinutes(int cleanupRateMinutes) {
        this.cleanupRateMinutes = cleanupRateMinutes;
    }

    // ── Convenience ──

    /**
     * Returns the TTL as a {@link Duration} for use by scheduling and
     * expiration logic. Consumers should prefer this over manual conversion.
     */
    public Duration getTtlDuration() {
        return Duration.ofMinutes(ttlMinutes);
    }

    /**
     * Returns the TTL in seconds for use with Redis {@code EX} commands.
     */
    public long getTtlSeconds() {
        return ttlMinutes * 60L;
    }

    /**
     * Returns the cleanup rate as a {@link Duration}.
     */
    public Duration getCleanupRateDuration() {
        return Duration.ofMinutes(cleanupRateMinutes);
    }
}
