package com.vnova.core.decision.model;

import com.vnova.contracts.action.ActionType;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Deterministic, normalized decision input for the core decision pipeline.
 */
public record NormalizedIntent(
        String tenantId,
        String sessionId,
        String requestId,
        ActionType actionType,
        Map<String, Object> actionPayload,
        Map<String, Object> metadata
) {
    public NormalizedIntent {
        actionPayload = immutableCopy(actionPayload);
        metadata = immutableCopy(metadata);
    }

    private static Map<String, Object> immutableCopy(Map<String, Object> source) {
        if (source == null || source.isEmpty()) {
            return Map.of();
        }
        return Collections.unmodifiableMap(new LinkedHashMap<>(source));
    }
}
