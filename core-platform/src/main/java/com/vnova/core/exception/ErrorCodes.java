package com.vnova.core.exception;

/**
 * Standardized error code constants used across core-platform exceptions.
 *
 * <p>
 * Each constant is a machine-readable string carried by {@link CoreException}
 * subclasses. API error responses include this code for client-side handling.
 * </p>
 */
public final class ErrorCodes {

    private ErrorCodes() {
        // utility class
    }

    /** Cross-tenant data access was denied. */
    public static final String TENANT_ACCESS_DENIED = "TENANT_ACCESS_DENIED";

    /** The caller is not authenticated. */
    public static final String UNAUTHORIZED = "UNAUTHORIZED";

    /** A required resource was not found. */
    public static final String NOT_FOUND = "NOT_FOUND";

    /** The request failed validation. */
    public static final String VALIDATION_FAILED = "VALIDATION_FAILED";

    /** The session has expired due to inactivity. */
    public static final String SESSION_EXPIRED = "SESSION_EXPIRED";
}
