package com.vnova.core.exception;

import org.springframework.http.HttpStatus;

/**
 * Application-specific exception with error code and HTTP status.
 */
public class CoreException extends RuntimeException {

    private final String errorCode;
    private final HttpStatus status;

    public CoreException(String errorCode, String message) {
        this(errorCode, message, HttpStatus.BAD_REQUEST);
    }

    public CoreException(String errorCode, String message, HttpStatus status) {
        super(message);
        this.errorCode = errorCode;
        this.status = status;
    }

    public String getErrorCode() { return errorCode; }
    public HttpStatus getStatus() { return status; }
}
