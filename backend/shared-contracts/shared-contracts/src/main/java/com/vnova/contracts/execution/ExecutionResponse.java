package com.vnova.contracts.execution;

import java.util.Map;

/**
 * Result of executing an action (e.g. product search, cart mutation).
 *
 * <p>
 * Pure Java — no Spring, no provider-specific annotations.
 * </p>
 *
 * @param success whether the execution completed successfully
 * @param message human-readable summary of the result
 * @param data    key-value result data to merge into conversation context
 */
public record ExecutionResponse(
        boolean success,
        String message,
        Map<String, Object> data) {

    /**
     * Convenience factory for a successful execution.
     */
    public static ExecutionResponse success(String message, Map<String, Object> data) {
        return new ExecutionResponse(true, message, data);
    }

    /**
     * Convenience factory for a failed execution.
     */
    public static ExecutionResponse failure(String message) {
        return new ExecutionResponse(false, message, Map.of());
    }
}
