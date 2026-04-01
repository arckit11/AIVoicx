package com.vnova.ai.llm.security.sanitization;

public class PromptBlockedException extends RuntimeException {

    public PromptBlockedException(String message) {
        super(message);
    }
}
