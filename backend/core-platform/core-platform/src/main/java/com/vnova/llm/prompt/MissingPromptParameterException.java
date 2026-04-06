package com.vnova.llm.prompt;

/**
 * Exception thrown when a required prompt variable is missing from the injected
 * parameters.
 */
public class MissingPromptParameterException extends RuntimeException {

    public MissingPromptParameterException(String variableName) {
        super("Missing prompt variable: " + variableName);
    }
}
