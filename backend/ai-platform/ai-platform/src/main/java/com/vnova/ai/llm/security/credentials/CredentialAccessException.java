package com.vnova.ai.llm.security.credentials;

public class CredentialAccessException extends RuntimeException {

    public CredentialAccessException(String message) {
        super(message);
    }

    public CredentialAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
