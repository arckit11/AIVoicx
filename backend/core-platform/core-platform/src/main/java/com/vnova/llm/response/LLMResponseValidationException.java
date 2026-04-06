package com.vnova.llm.response;

import java.io.Serial;

/**
 * Exception thrown when the {@link LLMResponseValidator} determines an
 * {@link LLMResponse} is invalid (e.g., hallucinated action, missing fields).
 */
public class LLMResponseValidationException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    public LLMResponseValidationException(String message) {
        super(message);
    }

    public LLMResponseValidationException(String message, Throwable cause) {
        super(message, cause);
    }
}
