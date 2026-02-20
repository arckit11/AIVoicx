package com.vnova.contracts.execution;

import java.util.Map;

/**
 * Response from the execution layer after performing an action.
 */
public record ExecutionResponse(
        boolean success,
        String message,
        Map<String, Object> data) {
    public static ExecutionResponse success(String message, Map<String, Object> data) {
        return new ExecutionResponse(true, message, data);
    }

    public static ExecutionResponse failure(String message) {
        return new ExecutionResponse(false, message, Map.of());
    }
}
