package com.vnova.core.exception;

/**
 * Exception thrown when the tenant context is missing from the current thread.
 */
public class MissingTenantContextException extends RuntimeException {

    public MissingTenantContextException(String message) {
        super(message);
    }
}
