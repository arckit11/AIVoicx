package com.vnova.execution.commerce.exception;

/**
 * Thrown when a requested item (product, cart, order) is not found.
 */
public class ItemNotFoundException extends RuntimeException {
    public ItemNotFoundException(String message) {
        super(message);
    }

    public ItemNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}
