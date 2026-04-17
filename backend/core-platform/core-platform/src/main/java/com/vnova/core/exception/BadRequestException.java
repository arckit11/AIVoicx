package com.vnova.core.exception;

/**
 * Exception thrown when a client request validation fails.
 * Should result in HTTP 400 BAD_REQUEST response.
 */
public class BadRequestException extends RuntimeException {
    private final String errorCode;

    public BadRequestException(String message) {
        super(message);
        this.errorCode = "BAD_REQUEST";
    }

    public BadRequestException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
