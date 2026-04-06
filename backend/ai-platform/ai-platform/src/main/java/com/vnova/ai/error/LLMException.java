package com.vnova.ai.error;

import java.time.Instant;
import java.util.Objects;

/**
 * Base exception for all LLM provider failures.
 *
 * <p>
 * Every provider adapter <b>must</b> catch vendor-specific exceptions and
 * re-throw them as an {@code LLMException} (or a subclass). This ensures that
 * raw provider errors <em>never</em> leak into the platform and that upstream
 * layers can handle failures through a single, well-known type.
 * </p>
 *
 * <h3>Metadata carried by every instance</h3>
 * <ul>
 * <li><b>errorType</b> – the {@link LLMErrorType} category (never
 * {@code null}).</li>
 * <li><b>provider</b> – identifier of the LLM provider (e.g. {@code "openai"},
 * {@code "anthropic"}).</li>
 * <li><b>model</b> – the model invoked (e.g. {@code "gpt-4o"}).</li>
 * <li><b>requestId</b> – a correlation / trace ID for the failing request;
 * may be {@code null} if the request never reached the provider.</li>
 * <li><b>timestamp</b> – the instant at which the error was captured.</li>
 * </ul>
 *
 * <h3>Design notes</h3>
 * <ul>
 * <li>Extends {@link RuntimeException} — LLM failures are generally
 * non-recoverable at the call-site and should propagate to a
 * centralized exception handler.</li>
 * <li>Immutable after construction (all fields are {@code final}).</li>
 * <li>Convenience factory methods ({@code of…}) allow concise, readable
 * creation from provider adapters.</li>
 * </ul>
 *
 * @since 1.0.0
 */
public class LLMException extends RuntimeException {

    private final LLMErrorType errorType;
    private final String provider;
    private final String model;
    private final String requestId;
    private final Instant timestamp;

    // ──────────────────────────────────────────────────────────────
    // Constructors
    // ──────────────────────────────────────────────────────────────

    /**
     * Full constructor.
     *
     * @param errorType the standardized error category (required)
     * @param provider  LLM provider identifier (required)
     * @param model     model identifier (required)
     * @param requestId correlation ID for the request (nullable)
     * @param message   human-readable detail message
     * @param cause     the original provider exception (nullable)
     */
    public LLMException(LLMErrorType errorType,
            String provider,
            String model,
            String requestId,
            String message,
            Throwable cause) {
        super(message, cause);
        this.errorType = Objects.requireNonNull(errorType, "errorType must not be null");
        this.provider = Objects.requireNonNull(provider, "provider must not be null");
        this.model = Objects.requireNonNull(model, "model must not be null");
        this.requestId = requestId; // nullable — request may not have been sent
        this.timestamp = Instant.now();
    }

    /**
     * Constructor without a root cause.
     */
    public LLMException(LLMErrorType errorType,
            String provider,
            String model,
            String requestId,
            String message) {
        this(errorType, provider, model, requestId, message, null);
    }

    // ──────────────────────────────────────────────────────────────
    // Factory methods
    // ──────────────────────────────────────────────────────────────

    /**
     * Create an {@code LLMException} wrapping a provider-specific cause.
     */
    public static LLMException of(LLMErrorType errorType,
            String provider,
            String model,
            String requestId,
            Throwable cause) {
        return new LLMException(
                errorType,
                provider,
                model,
                requestId,
                buildDefaultMessage(errorType, provider, model),
                cause);
    }

    /**
     * Create an {@code LLMException} with a custom detail message and cause.
     */
    public static LLMException of(LLMErrorType errorType,
            String provider,
            String model,
            String requestId,
            String message,
            Throwable cause) {
        return new LLMException(errorType, provider, model, requestId, message, cause);
    }

    /**
     * Create an {@code LLMException} without a root cause (e.g. for invalid
     * response scenarios detected by the adapter itself).
     */
    public static LLMException of(LLMErrorType errorType,
            String provider,
            String model,
            String requestId) {
        return new LLMException(
                errorType,
                provider,
                model,
                requestId,
                buildDefaultMessage(errorType, provider, model));
    }

    // ──────────────────────────────────────────────────────────────
    // Accessors
    // ──────────────────────────────────────────────────────────────

    /** Standardized error category. Never {@code null}. */
    public LLMErrorType errorType() {
        return errorType;
    }

    /** LLM provider identifier (e.g. {@code "openai"}). Never {@code null}. */
    public String provider() {
        return provider;
    }

    /** Model invoked (e.g. {@code "gpt-4o"}). Never {@code null}. */
    public String model() {
        return model;
    }

    /** Correlation / trace ID for the failing request. May be {@code null}. */
    public String requestId() {
        return requestId;
    }

    /** Instant at which the error was captured. Never {@code null}. */
    public Instant timestamp() {
        return timestamp;
    }

    /**
     * HTTP status code recommended by the underlying {@link LLMErrorType}.
     * Convenience delegate so callers don't need to dereference the enum.
     */
    public int httpStatus() {
        return errorType.httpStatus();
    }

    /**
     * Whether this failure category is generally safe to retry.
     * Convenience delegate so callers don't need to dereference the enum.
     */
    public boolean isRetryable() {
        return errorType.isRetryable();
    }

    // ──────────────────────────────────────────────────────────────
    // Internals
    // ──────────────────────────────────────────────────────────────

    private static String buildDefaultMessage(LLMErrorType errorType,
            String provider,
            String model) {
        return "LLM error [%s] from provider '%s' (model: %s): %s"
                .formatted(errorType.name(), provider, model, errorType.description());
    }

    /**
     * Structured string for log output and diagnostics.
     */
    @Override
    public String toString() {
        return "LLMException{" +
                "errorType=" + errorType +
                ", provider='" + provider + '\'' +
                ", model='" + model + '\'' +
                ", requestId='" + requestId + '\'' +
                ", timestamp=" + timestamp +
                ", message='" + getMessage() + '\'' +
                '}';
    }
}
