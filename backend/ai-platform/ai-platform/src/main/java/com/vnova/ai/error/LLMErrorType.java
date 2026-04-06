package com.vnova.ai.error;

/**
 * Centralized enumeration of standard LLM error types.
 *
 * <p>
 * Purpose: normalize errors across <em>all</em> LLM providers so that
 * upper layers can react to a well-known, provider-agnostic failure
 * category instead of parsing vendor-specific payloads.
 * </p>
 *
 * <p>
 * Each constant carries:
 * <ul>
 * <li><b>httpStatus</b> – the recommended HTTP status code to surface
 * when this error reaches the API boundary.</li>
 * <li><b>retryable</b> – whether the caller should consider automatic
 * retry (subject to back-off / budget policies).</li>
 * <li><b>description</b> – a human-readable summary for logs and
 * diagnostics.</li>
 * </ul>
 *
 * @since 1.0.0
 */
public enum LLMErrorType {

    /**
     * The LLM provider did not respond within the configured timeout window.
     */
    TIMEOUT(504, true, "LLM provider did not respond within the configured timeout"),

    /**
     * The provider enforced a rate-limit (HTTP 429 or equivalent).
     */
    RATE_LIMIT(429, true, "Rate limit exceeded for the LLM provider"),

    /**
     * The provider returned a server-side error (5xx or equivalent).
     */
    PROVIDER_ERROR(502, true, "LLM provider returned a server-side error"),

    /**
     * A transport-level failure prevented the request from reaching the provider.
     */
    NETWORK_ERROR(503, true, "Network error while communicating with the LLM provider"),

    /**
     * The API key, token, or credentials were rejected by the provider.
     */
    AUTHENTICATION_ERROR(401, false, "Authentication failed with the LLM provider"),

    /**
     * The provider returned a response that could not be parsed or
     * violated the expected contract.
     */
    INVALID_RESPONSE(502, false, "LLM provider returned an invalid or unparseable response");

    private final int httpStatus;
    private final boolean retryable;
    private final String description;

    LLMErrorType(int httpStatus, boolean retryable, String description) {
        this.httpStatus = httpStatus;
        this.retryable = retryable;
        this.description = description;
    }

    /**
     * Recommended HTTP status code when this error surfaces at the API boundary.
     */
    public int httpStatus() {
        return httpStatus;
    }

    /**
     * Whether this error category is generally safe to retry.
     */
    public boolean isRetryable() {
        return retryable;
    }

    /**
     * Human-readable summary suitable for log messages and diagnostics.
     */
    public String description() {
        return description;
    }
}
