package com.vnova.llm.response;

import java.io.Serial;

/**
 * Exception thrown when the {@link LLMResponseParser} fails to parse a JSON
 * string into an {@link LLMResponse} object.
 */
public class LLMResponseParsingException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    public LLMResponseParsingException(String message) {
        super(message);
    }

    public LLMResponseParsingException(String message, Throwable cause) {
        super(message, cause);
    }
}
