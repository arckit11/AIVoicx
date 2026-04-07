package com.vnova.ai.error;

import java.time.Duration;
import java.util.Objects;

/**
 * Specialized exception thrown when an LLM request exceeds the configured
 * timeout threshold.
 *
 * <p>
 * Extends {@link LLMException} with timeout-specific metadata so that
 * exception handlers can provide precise diagnostic information —
 * particularly the configured timeout value that was breached.
 * </p>
 *
 * <h3>Key guarantees</h3>
 * <ul>
 * <li>Always categorised as {@link LLMErrorType#TIMEOUT}.</li>
 * <li>Always {@link #isRetryable() retryable} (inherited from the
 * TIMEOUT error type).</li>
 * <li>Carries the configured {@link #configuredTimeout()} so callers
 * know the limit that was exceeded.</li>
 * <li>The pending provider request is already cancelled by the time
 * this exception propagates — no threads remain blocked.</li>
 * </ul>
 *
 * @since 1.0.0
 */
public final class LLMTimeoutException extends LLMException {

    private final Duration configuredTimeout;

    /**
     * Full constructor.
     *
     * @param provider          LLM provider identifier
     * @param model             model identifier
     * @param requestId         correlation ID (nullable)
     * @param configuredTimeout the timeout duration that was exceeded
     * @param cause             the original timeout exception (nullable)
     */
    public LLMTimeoutException(String provider,
            String model,
            String requestId,
            Duration configuredTimeout,
            Throwable cause) {
        super(LLMErrorType.TIMEOUT,
                provider,
                model,
                requestId,
                buildTimeoutMessage(provider, model, configuredTimeout),
                cause);
        this.configuredTimeout = Objects.requireNonNull(configuredTimeout,
                "configuredTimeout must not be null");
    }

    /**
     * Constructor without a root cause.
     */
    public LLMTimeoutException(String provider,
            String model,
            String requestId,
            Duration configuredTimeout) {
        this(provider, model, requestId, configuredTimeout, null);
    }

    // ── Factory ──────────────────────────────────────────────────

    /**
     * Create an {@code LLMTimeoutException} wrapping a raw timeout cause.
     */
    public static LLMTimeoutException of(String provider,
            String model,
            String requestId,
            Duration configuredTimeout,
            Throwable cause) {
        return new LLMTimeoutException(provider, model, requestId,
                configuredTimeout, cause);
    }

    // ── Accessors ────────────────────────────────────────────────

    /**
     * The timeout duration that was configured and exceeded.
     */
    public Duration configuredTimeout() {
        return configuredTimeout;
    }

    /**
     * Configured timeout in milliseconds — convenience for logging and
     * structured responses.
     */
    public long configuredTimeoutMs() {
        return configuredTimeout.toMillis();
    }

    // ── Internal ─────────────────────────────────────────────────

    private static String buildTimeoutMessage(String provider,
            String model,
            Duration timeout) {
        return "LLM request to provider '%s' (model: %s) timed out after %d ms"
                .formatted(provider, model, timeout.toMillis());
    }

    @Override
    public String toString() {
        return "LLMTimeoutException{" +
                "provider='" + provider() + '\'' +
                ", model='" + model() + '\'' +
                ", requestId='" + requestId() + '\'' +
                ", configuredTimeoutMs=" + configuredTimeout.toMillis() +
                ", timestamp=" + timestamp() +
                '}';
    }
}
