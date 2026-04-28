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

    /** A user already exists for the requested unique identifier. */
    public static final String USER_ALREADY_EXISTS = "USER_ALREADY_EXISTS";

    /** The session has expired due to inactivity. */
    public static final String SESSION_EXPIRED = "SESSION_EXPIRED";

    /** Session creation failed due to a persistence or infrastructure error. */
    public static final String SESSION_CREATION_FAILED = "SESSION_CREATION_FAILED";

    /** The session is already closed and cannot be modified. */
    public static final String SESSION_ALREADY_CLOSED = "SESSION_ALREADY_CLOSED";

    /** The tenant in the request does not match the authenticated tenant. */
    public static final String TENANT_MISMATCH = "TENANT_MISMATCH";
}
