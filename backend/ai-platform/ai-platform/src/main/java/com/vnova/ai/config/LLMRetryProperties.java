package com.vnova.ai.config;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Configurable retry policy for transient LLM provider failures.
 *
 * <p>
 * Properties are bound from {@code vnova.llm.retry.*} and validated at
 * startup to ensure fail-fast behaviour on invalid configuration.
 * </p>
 *
 * <h3>Example {@code application.yml}</h3>
 * 
 * <pre>{@code
 * vnova:
 *   llm:
 *     retry:
 *       max-attempts: 3
 *       initial-delay-ms: 500
 *       max-delay-ms: 10000
 *       multiplier: 2.0
 *       jitter-factor: 0.5
 * }</pre>
 *
 * @since 1.0.0
 */
@ConfigurationProperties(prefix = "vnova.llm.retry")
@Validated
public class LLMRetryProperties {

    /**
     * Maximum number of retry attempts (excluding the initial call).
     * <p>
     * Set to {@code 0} to disable retries entirely.
     * </p>
     */
    @Min(value = 0, message = "vnova.llm.retry.max-attempts must be >= 0")
    private int maxAttempts = 3;

    /**
     * Initial delay before the first retry, in milliseconds.
     * Subsequent retries are multiplied by {@link #multiplier}.
     */
    @Positive(message = "vnova.llm.retry.initial-delay-ms must be positive")
    private long initialDelayMs = 500;

    /**
     * Upper bound for the computed delay, in milliseconds.
     * Prevents exponential backoff from growing unbounded.
     */
    @Positive(message = "vnova.llm.retry.max-delay-ms must be positive")
    private long maxDelayMs = 10_000;

    /**
     * Multiplier applied to the delay after each retry attempt
     * (exponential backoff factor).
     */
    @DecimalMin(value = "1.0", message = "vnova.llm.retry.multiplier must be >= 1.0")
    private double multiplier = 2.0;

    /**
     * Jitter factor (0.0–1.0) applied to the computed delay.
     * <p>
     * {@code 0.0} = no jitter (deterministic delays);
     * {@code 0.5} = up to ±50% randomisation to spread retry storms.
     * </p>
     */
    @DecimalMin(value = "0.0", message = "vnova.llm.retry.jitter-factor must be >= 0.0")
    private double jitterFactor = 0.5;

    // ── Getters & setters ────────────────────────────────────────

    public int getMaxAttempts() {
        return maxAttempts;
    }

    public void setMaxAttempts(int maxAttempts) {
        this.maxAttempts = maxAttempts;
    }

    public long getInitialDelayMs() {
        return initialDelayMs;
    }

    public void setInitialDelayMs(long initialDelayMs) {
        this.initialDelayMs = initialDelayMs;
    }

    public long getMaxDelayMs() {
        return maxDelayMs;
    }

    public void setMaxDelayMs(long maxDelayMs) {
        this.maxDelayMs = maxDelayMs;
    }

    public double getMultiplier() {
        return multiplier;
    }

    public void setMultiplier(double multiplier) {
        this.multiplier = multiplier;
    }

    public double getJitterFactor() {
        return jitterFactor;
    }

    public void setJitterFactor(double jitterFactor) {
        this.jitterFactor = jitterFactor;
    }

    @Override
    public String toString() {
        return "LLMRetryProperties{" +
                "maxAttempts=" + maxAttempts +
                ", initialDelayMs=" + initialDelayMs +
                ", maxDelayMs=" + maxDelayMs +
                ", multiplier=" + multiplier +
                ", jitterFactor=" + jitterFactor +
                '}';
    }
}
