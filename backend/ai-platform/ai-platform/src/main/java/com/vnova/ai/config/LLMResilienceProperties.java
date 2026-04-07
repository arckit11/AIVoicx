package com.vnova.ai.config;

import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Configurable resilience properties for the LLM abstraction layer.
 *
 * <p>
 * Consolidates both <b>retry</b> and <b>fallback</b> policies into a single,
 * validated configuration namespace. All values are loaded from
 * {@code llm.resilience.*} and can be overridden at runtime through standard
 * Spring mechanisms (environment variables, system properties, config server).
 * </p>
 *
 * <h3>Example {@code application.yml}</h3>
 * 
 * <pre>{@code
 * llm:
 *   resilience:
 *     retry-attempts: 3
 *     retry-delay-millis: 500
 *     fallback-enabled: false
 *     fallback-provider: ""
 * }</pre>
 *
 * <h3>Environment variable overrides</h3>
 * 
 * <pre>
 * LLM_RESILIENCE_RETRY_ATTEMPTS=5
 * LLM_RESILIENCE_RETRY_DELAY_MILLIS=1000
 * LLM_RESILIENCE_FALLBACK_ENABLED=true
 * LLM_RESILIENCE_FALLBACK_PROVIDER=anthropic
 * </pre>
 *
 * @since 1.0.0
 */
@ConfigurationProperties(prefix = "llm.resilience")
@Validated
public class LLMResilienceProperties {

    // ──────────────────────────────────────────────────────────────
    // Retry configuration
    // ──────────────────────────────────────────────────────────────

    /**
     * Number of retry attempts for transient LLM failures.
     * <p>
     * {@code 0} disables retries. Only errors flagged as retryable
     * (via {@link com.vnova.ai.error.LLMErrorType#isRetryable()}) are retried.
     * </p>
     */
    @Min(value = 0, message = "llm.resilience.retry-attempts must be >= 0")
    private int retryAttempts = 3;

    /**
     * Delay in milliseconds before the first retry attempt.
     * <p>
     * Must be {@code >= 0}. A value of {@code 0} means immediate retry
     * (not recommended for production).
     * </p>
     */
    @Min(value = 0, message = "llm.resilience.retry-delay-millis must be >= 0")
    private long retryDelayMillis = 500;

    // ──────────────────────────────────────────────────────────────
    // Fallback configuration
    // ──────────────────────────────────────────────────────────────

    /**
     * When {@code true}, the platform will attempt to route a failed LLM
     * request to the configured {@link #fallbackProvider} instead of
     * surfacing the error immediately.
     */
    private boolean fallbackEnabled = false;

    /**
     * The provider name used as a fallback when the primary LLM provider
     * fails. <b>Required when {@link #fallbackEnabled} is {@code true}.</b>
     * <p>
     * Must match a registered {@link com.vnova.ai.client.LLMClient} bean name
     * or provider identifier (e.g., {@code "anthropic"}, {@code "gemini"}).
     * </p>
     */
    private String fallbackProvider = "";

    // ──────────────────────────────────────────────────────────────
    // Cross-field validation
    // ──────────────────────────────────────────────────────────────

    /**
     * Validates cross-field constraints that cannot be expressed with
     * single-field annotations.
     *
     * @throws IllegalStateException if fallback is enabled but no provider is set
     */
    public void validate() {
        if (fallbackEnabled && (fallbackProvider == null || fallbackProvider.isBlank())) {
            throw new IllegalStateException(
                    "llm.resilience.fallback-provider must be set when llm.resilience.fallback-enabled is true");
        }
    }

    // ──────────────────────────────────────────────────────────────
    // Getters & setters
    // ──────────────────────────────────────────────────────────────

    public int getRetryAttempts() {
        return retryAttempts;
    }

    public void setRetryAttempts(int retryAttempts) {
        this.retryAttempts = retryAttempts;
    }

    public long getRetryDelayMillis() {
        return retryDelayMillis;
    }

    public void setRetryDelayMillis(long retryDelayMillis) {
        this.retryDelayMillis = retryDelayMillis;
    }

    public boolean isFallbackEnabled() {
        return fallbackEnabled;
    }

    public void setFallbackEnabled(boolean fallbackEnabled) {
        this.fallbackEnabled = fallbackEnabled;
    }

    public String getFallbackProvider() {
        return fallbackProvider;
    }

    public void setFallbackProvider(String fallbackProvider) {
        this.fallbackProvider = fallbackProvider;
    }

    @Override
    public String toString() {
        return "LLMResilienceProperties{" +
                "retryAttempts=" + retryAttempts +
                ", retryDelayMillis=" + retryDelayMillis +
                ", fallbackEnabled=" + fallbackEnabled +
                ", fallbackProvider='" + fallbackProvider + '\'' +
                '}';
    }
}
