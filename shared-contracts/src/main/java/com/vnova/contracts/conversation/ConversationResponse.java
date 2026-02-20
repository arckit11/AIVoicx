package com.vnova.contracts.conversation;

import com.vnova.contracts.action.ActionType;
import java.util.Map;

/**
 * Response sent back to the client after a conversation turn.
 */
public record ConversationResponse(
        String sessionId,
        String assistantMessage,
        ActionType actionType,
        Map<String, Object> actionPayload,
        boolean success) {
    public static ConversationResponse success(String sessionId, String message,
            ActionType actionType, Map<String, Object> payload) {
        return new ConversationResponse(sessionId, message, actionType, payload, true);
    }

    public static ConversationResponse failure(String sessionId, String errorMessage) {
        return new ConversationResponse(sessionId, errorMessage, ActionType.UNKNOWN, Map.of(), false);
    }
}
