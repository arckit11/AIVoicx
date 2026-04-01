package com.vnova.contracts.conversation;

import java.util.Map;

/**
 * Outbound conversation response returned to the caller.
 *
 * <p>
 * Pure Java — no Spring, no provider-specific annotations.
 * </p>
 *
 * @param success          whether the conversation turn completed successfully
 * @param assistantMessage the assistant's reply to the user
 * @param metadata         optional response-level metadata
 */
public record ConversationResponse(
        boolean success,
        String assistantMessage,
        Map<String, Object> metadata) {

    /**
     * Convenience factory for a successful response.
     */
    public static ConversationResponse success(String assistantMessage, Map<String, Object> metadata) {
        return new ConversationResponse(true, assistantMessage, metadata);
    }

    /**
     * Convenience factory for a failed response.
     */
    public static ConversationResponse failure(String errorMessage) {
        return new ConversationResponse(false, errorMessage, Map.of());
    }
}
