package com.vnova.ai.error;

import java.time.Instant;

/**
 * Structured error response returned to callers when an LLM invocation fails.
 *
 * <p>
 * This ensures that provider failures are communicated as predictable,
 * machine-parseable payloads rather than raw stack traces or unstructured
 * error messages.
 * </p>
 *
 * @since 1.0.0
 */
public record LLMErrorResponse(
        String errorType,
        int httpStatus,
        String message,
        String provider,
        String model,
        String requestId,
        boolean retryable,
        Instant timestamp,
        Long configuredTimeoutMs) {

    /**
     * Build an {@code LLMErrorResponse} directly from an {@link LLMException}.
     *
     * <p>
     * If the exception is an {@link LLMTimeoutException}, the configured
     * timeout value is included in the response.
     * </p>
     */
    public static LLMErrorResponse from(LLMException ex) {
        Long timeoutMs = null;
        if (ex instanceof LLMTimeoutException timeoutEx) {
            timeoutMs = timeoutEx.configuredTimeoutMs();
        }

        return new LLMErrorResponse(
                ex.errorType().name(),
                ex.httpStatus(),
                ex.getMessage(),
                ex.provider(),
                ex.model(),
                ex.requestId(),
                ex.isRetryable(),
                ex.timestamp(),
                timeoutMs);
    }
}
