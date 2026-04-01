package com.vnova.llm.response;

public class LLMResponseValidationException extends RuntimeException {

    public LLMResponseValidationException(String message) {
        super(message);
    }

    public LLMResponseValidationException(String message, Throwable cause) {
        super(message, cause);
    }
}
