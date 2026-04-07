package com.vnova.ai.config;

import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Configuration for LLM response performance monitoring.
 *
 * <p>
 * Binds to {@code llm.performance.*} and is loaded from
 * {@code application.yml}, {@code application.properties}, or overridden
 * via environment variables using Spring's relaxed binding.
 * </p>
 *
 * <h3>Example {@code application.yml}</h3>
 * 
 * <pre>{@code
 * llm:
 *   performance:
 *     slow-response-threshold-millis: 5000
 * }</pre>
 *
 * <h3>Environment variable override</h3>
 * 
 * <pre>
 * LLM_PERFORMANCE_SLOW_RESPONSE_THRESHOLD_MILLIS = 10000
 * </pre>
 *
 * <p>
 * The threshold must be strictly greater than zero. If an invalid value
 * is provided, the application <b>fails at startup</b> thanks to
 * {@code @Validated} + Jakarta Bean Validation.
 * </p>
 *
 * <p>
 * This class defines configuration only — it does <b>not</b> contain
 * any monitoring or logging logic. Consumers (e.g. decorator clients)
 * read the threshold and decide how to act on it.
 * </p>
 *
 * @since 1.0.0
 */
@ConfigurationProperties(prefix = "llm.performance")
@Validated
public class LLMPerformanceProperties {

    /**
     * Duration (in milliseconds) after which an LLM response is
     * considered <em>slow</em>.
     *
     * <p>
     * When a response time exceeds this threshold, the platform may
     * emit a structured warning log for observability. This does
     * <b>not</b> cancel or reject the request — for hard limits,
     * see {@link LLMTimeoutProperties}.
     * </p>
     *
     * <p>
     * Default: {@code 5000} (5 seconds).
     * </p>
     */
    @Positive(message = "llm.performance.slow-response-threshold-millis must be > 0")
    private long slowResponseThresholdMillis = 5_000L;

    // ──────────────────────────────────────────────────────────────
    // Getter & Setter
    // ──────────────────────────────────────────────────────────────

    public long getSlowResponseThresholdMillis() {
        return slowResponseThresholdMillis;
    }

    public void setSlowResponseThresholdMillis(long slowResponseThresholdMillis) {
        this.slowResponseThresholdMillis = slowResponseThresholdMillis;
    }

    @Override
    public String toString() {
        return "LLMPerformanceProperties{" +
                "slowResponseThresholdMillis=" + slowResponseThresholdMillis +
                '}';
    }
}
