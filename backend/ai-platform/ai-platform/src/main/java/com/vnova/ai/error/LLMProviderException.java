package com.vnova.ai.error;

/**
 * Specialized exception thrown when an LLM provider returns a server-side error
 * (HTTP 5xx).
 *
 * <p>
 * Always categorised as {@link LLMErrorType#PROVIDER_ERROR}.
 * </p>
 *
 * @since 1.0.0
 */
public final class LLMProviderException extends LLMException {

    public LLMProviderException(String provider,
            String model,
            String requestId,
            String message,
            Throwable cause) {
        super(LLMErrorType.PROVIDER_ERROR, provider, model, requestId, message, cause);
    }

    public static LLMProviderException of(String provider,
            String model,
            String requestId,
            String message,
            Throwable cause) {
        return new LLMProviderException(provider, model, requestId, message, cause);
    }
}
