package com.voixnova.core.actions.dto;

import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import com.vnova.contracts.action.ActionType;

/**
 * Structured response returned from action-agent execution.
 *
 * @param status execution outcome
 * @param action action that was executed
 * @param data structured output payload
 * @param errorCode machine-readable error code, nullable on success
 * @param errorMessage human-readable error message, nullable on success
 * @param timestamp response creation timestamp
 */
public record ActionExecutionResponse(
        ActionExecutionStatus status,
        ActionType action,
        Map<String, Object> data,
        String errorCode,
        String errorMessage,
        Instant timestamp) {

    public ActionExecutionResponse {
        data = immutableCopy(data);
    }

    private static Map<String, Object> immutableCopy(Map<String, Object> source) {
        if (source == null || source.isEmpty()) {
            return Map.of();
        }
        return Collections.unmodifiableMap(new LinkedHashMap<>(source));
    }
}
