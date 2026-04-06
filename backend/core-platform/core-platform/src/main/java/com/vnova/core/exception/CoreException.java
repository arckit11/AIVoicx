package com.vnova.core.exception;

import org.springframework.http.HttpStatus;

/**
 * Base exception for all core-platform domain errors.
 *
 * <p>
 * Carries a machine-readable error code and an HTTP status so that
 * exception handlers can map it to a consistent API error response.
 * </p>
 */
public class CoreException extends RuntimeException {

    private final String errorCode;
    private final HttpStatus status;

    /**
     * Constructs a new core exception.
     *
     * @param errorCode machine-readable error code (e.g. "MEMORY_CONFLICT")
     * @param message   human-readable detail message
     * @param status    suggested HTTP status for API responses
     */
    public CoreException(String errorCode, String message, HttpStatus status) {
        super(message);
        this.errorCode = errorCode;
        this.status = status;
    }

    /**
     * Constructs a new core exception with a cause.
     */
    public CoreException(String errorCode, String message, HttpStatus status, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
        this.status = status;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public HttpStatus getStatus() {
        return status;
    }

    @Override
    public String toString() {
        return "CoreException{" +
                "errorCode='" + errorCode + '\'' +
                ", status=" + status +
                ", message='" + getMessage() + '\'' +
                '}';
    }
}
