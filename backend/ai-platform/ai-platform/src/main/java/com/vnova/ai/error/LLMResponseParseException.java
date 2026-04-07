package com.vnova.ai.error;

/**
 * Specialized exception thrown when an LLM provider returns a response that
 * could
 * not be parsed or violates expected contract.
 *
 * <p>
 * Always categorised as {@link LLMErrorType#INVALID_RESPONSE}.
 * </p>
 *
 * @since 1.0.0
 */
public final class LLMResponseParseException extends LLMException {

    public LLMResponseParseException(String provider,
            String model,
            String requestId,
            String message,
            Throwable cause) {
        super(LLMErrorType.INVALID_RESPONSE, provider, model, requestId, message, cause);
    }

    public static LLMResponseParseException of(String provider,
            String model,
            String requestId,
            String message,
            Throwable cause) {
        return new LLMResponseParseException(provider, model, requestId, message, cause);
    }
}
