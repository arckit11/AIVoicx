package com.vnova.llm.response;

public class LLMResponseParsingException extends RuntimeException {

    public LLMResponseParsingException(String message) {
        super(message);
    }

    public LLMResponseParsingException(String message, Throwable cause) {
        super(message, cause);
    }
}
