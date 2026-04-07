package com.vnova.core.exception;

/**
 * Immutable API error response used by the global exception handler.
 */
public final class ApiError {

    private final String error;
    private final String message;

    public ApiError(String error, String message) {
        this.error = error;
        this.message = message;
    }

    public String getError() {
        return error;
    }

    public String getMessage() {
        return message;
    }
}

