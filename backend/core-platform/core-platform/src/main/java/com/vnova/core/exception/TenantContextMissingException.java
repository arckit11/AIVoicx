package com.vnova.core.exception;

/**
 * Exception thrown when the tenant context is missing or accessed before
 * initialization.
 */
public class TenantContextMissingException extends RuntimeException {

    public TenantContextMissingException(String message) {
        super(message);
    }
}
