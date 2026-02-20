package com.vnova.contracts.conversation;

import java.util.Map;

/**
 * Incoming conversation request from the client.
 */
public record ConversationRequest(
        String sessionId,
        String tenantId,
        String userMessage,
        Map<String, Object> metadata) {
    public ConversationRequest {
        if (userMessage == null || userMessage.isBlank()) {
            throw new IllegalArgumentException("userMessage must not be blank");
        }
        if (metadata == null) {
            metadata = Map.of();
        }
    }
}
