package com.voixnova.core.middleware;

/**
 * Thread-local holder for the correlation ID, making it accessible
 * throughout the request lifecycle without passing it explicitly.
 */
public final class CorrelationIdHolder {

    private static final ThreadLocal<String> CORRELATION_ID = new ThreadLocal<>();

    private CorrelationIdHolder() {
        // utility class
    }

    /**
     * Returns the correlation ID for the current thread/request.
     */
    public static String get() {
        return CORRELATION_ID.get();
    }

    /**
     * Sets the correlation ID for the current thread/request.
     */
    public static void set(String correlationId) {
        CORRELATION_ID.set(correlationId);
    }

    /**
     * Clears the correlation ID from the current thread to prevent leaking
     * into subsequent requests handled by the same thread.
     */
    public static void clear() {
        CORRELATION_ID.remove();
    }
}
