package com.vnova.contracts.execution;

import com.vnova.contracts.action.ActionType;
import java.util.Map;

/**
 * Request sent to the execution layer to perform a deterministic action.
 */
public record ExecutionRequest(
        String sessionId,
        ActionType actionType,
        Map<String, Object> payload) {
    public ExecutionRequest {
        if (actionType == null) {
            throw new IllegalArgumentException("actionType must not be null");
        }
        if (payload == null) {
            payload = Map.of();
        }
    }
}
