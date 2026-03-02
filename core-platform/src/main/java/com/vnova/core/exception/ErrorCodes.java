package com.vnova.core.exception;

/**
 * Centralized error code constants.
 */
public final class ErrorCodes {

    private ErrorCodes() {
    }

    public static final String INVALID_REQUEST = "INVALID_REQUEST";
    public static final String INVALID_PAYLOAD = "INVALID_PAYLOAD";
    public static final String UNSUPPORTED_ACTION = "UNSUPPORTED_ACTION";
    public static final String UNAUTHORIZED = "UNAUTHORIZED";
    public static final String SESSION_NOT_FOUND = "SESSION_NOT_FOUND";
    public static final String SESSION_EXPIRED = "SESSION_EXPIRED";
    public static final String TENANT_ACCESS_DENIED = "TENANT_ACCESS_DENIED";
    public static final String AI_FAILURE = "AI_FAILURE";
    public static final String EXECUTION_FAILURE = "EXECUTION_FAILURE";
    public static final String INTERNAL_ERROR = "INTERNAL_ERROR";
}
