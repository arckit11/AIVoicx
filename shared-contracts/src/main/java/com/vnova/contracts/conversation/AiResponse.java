package com.vnova.contracts.conversation;

import com.vnova.contracts.action.ActionType;
import java.util.List;
import java.util.Map;

/**
 * Structured response from the AI reasoning layer.
 */
public record AiResponse(
        String message,
        ActionType actionType,
        Map<String, Object> actionPayload,
        Map<String, Object> contextUpdates,
        Map<String, Object> userContextUpdates,
        List<String> suggestedFollowUps,
        double confidence) {
    public AiResponse {
        if (message == null) {
            message = "";
        }
        if (actionType == null) {
            actionType = ActionType.UNKNOWN;
        }
        if (actionPayload == null) {
            actionPayload = Map.of();
        }
        if (contextUpdates == null) {
            contextUpdates = Map.of();
        }
        if (userContextUpdates == null) {
            userContextUpdates = Map.of();
        }
        if (suggestedFollowUps == null) {
            suggestedFollowUps = List.of();
        }
    }
}
