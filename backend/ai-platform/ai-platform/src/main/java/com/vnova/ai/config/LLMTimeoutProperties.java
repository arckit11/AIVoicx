package com.vnova.ai.config;

import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Dedicated configuration for LLM request timeout enforcement.
 *
 * <p>
 * Binds to {@code llm.timeout.*} and is loaded from
 * {@code application.yml}, {@code application.properties}, or overridden
 * via environment variables using Spring's relaxed binding:
 * </p>
 *
 * <h3>Example {@code application.yml}</h3>
 * 
 * <pre>{@code
 * llm:
 *   timeout:
 *     request-timeout-millis: 30000
 * }</pre>
 *
 * <h3>Environment variable override</h3>
 * 
 * <pre>
 * LLM_TIMEOUT_REQUEST_TIMEOUT_MILLIS = 60000
 * </pre>
 *
 * <p>
 * The value must be strictly greater than zero. If an invalid value is
 * provided, the application <b>fails at startup</b> thanks to
 * {@code @Validated} + Jakarta Bean Validation.
 * </p>
 *
 * @since 1.0.0
 */
@ConfigurationProperties(prefix = "llm.timeout")
@Validated
public class LLMTimeoutProperties {

    /**
     * Maximum time (in milliseconds) the platform will wait for a single
     * LLM provider response before cancelling the request.
     *
     * <p>
     * Applies to both the primary and fallback provider paths.
     * When exceeded, a {@link com.vnova.ai.error.LLMTimeoutException}
     * is thrown and the request may be retried according to the
     * resilience policy.
     * </p>
     *
     * <p>
     * Default: {@code 30000} (30 seconds).
     * </p>
     */
    @Positive(message = "llm.timeout.request-timeout-millis must be > 0")
    private long requestTimeoutMillis = 30_000L;

    // ──────────────────────────────────────────────────────────────
    // Getter & Setter
    // ──────────────────────────────────────────────────────────────

    public long getRequestTimeoutMillis() {
        return requestTimeoutMillis;
    }

    public void setRequestTimeoutMillis(long requestTimeoutMillis) {
        this.requestTimeoutMillis = requestTimeoutMillis;
    }

    @Override
    public String toString() {
        return "LLMTimeoutProperties{" +
                "requestTimeoutMillis=" + requestTimeoutMillis +
                '}';
    }
}
