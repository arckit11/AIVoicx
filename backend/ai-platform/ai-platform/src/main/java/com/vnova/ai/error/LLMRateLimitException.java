package com.vnova.ai.error;

/**
 * Specialized exception thrown when an LLM request fails due to provider rate
 * limits.
 *
 * <p>
 * Always categorised as {@link LLMErrorType#RATE_LIMIT}.
 * </p>
 *
 * @since 1.0.0
 */
public final class LLMRateLimitException extends LLMException {

    public LLMRateLimitException(String provider,
            String model,
            String requestId,
            String message,
            Throwable cause) {
        super(LLMErrorType.RATE_LIMIT, provider, model, requestId, message, cause);
    }

    public static LLMRateLimitException of(String provider,
            String model,
            String requestId,
            String message,
            Throwable cause) {
        return new LLMRateLimitException(provider, model, requestId, message, cause);
    }
}
