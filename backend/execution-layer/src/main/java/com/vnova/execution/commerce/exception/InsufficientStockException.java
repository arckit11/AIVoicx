package com.vnova.execution.commerce.exception;

/**
 * Thrown when an operation cannot be completed due to insufficient stock.
 */
public class InsufficientStockException extends RuntimeException {
    public InsufficientStockException(String message) {
        super(message);
    }

    public InsufficientStockException(String message, Throwable cause) {
        super(message, cause);
    }
}
