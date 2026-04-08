package com.voixnova.core.actions.execution;

import java.time.Instant;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vnova.contracts.action.ActionType;
import com.voixnova.core.actions.dto.ActionExecutionResponse;
import com.voixnova.core.actions.dto.ActionExecutionStatus;

/**
 * Builds structured action execution responses from raw handler outputs.
 */
@Component
public class ActionResponseBuilder {

    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {
    };

    private final ObjectMapper objectMapper;

    public ActionResponseBuilder(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public ActionExecutionResponse buildSuccess(ActionType action, Object result) {
        return new ActionExecutionResponse(
                ActionExecutionStatus.SUCCESS,
                action,
                normalize(result),
                null,
                null,
                Instant.now());
    }

    public ActionExecutionResponse buildFailure(ActionType action, String errorCode, String errorMessage) {
        return new ActionExecutionResponse(
                ActionExecutionStatus.FAILURE,
                action,
                Map.of(),
                errorCode,
                errorMessage,
                Instant.now());
    }

    private Map<String, Object> normalize(Object result) {
        if (result == null) {
            return Map.of();
        }
        if (result instanceof Map<?, ?> rawMap) {
            return rawMap.entrySet().stream()
                    .collect(java.util.stream.Collectors.toMap(
                            e -> String.valueOf(e.getKey()),
                            Map.Entry::getValue,
                            (left, right) -> right,
                            java.util.LinkedHashMap::new));
        }
        if (result instanceof String || result instanceof Number || result instanceof Boolean || result instanceof Enum<?>) {
            return Map.of("value", result);
        }
        return objectMapper.convertValue(result, MAP_TYPE);
    }
}
