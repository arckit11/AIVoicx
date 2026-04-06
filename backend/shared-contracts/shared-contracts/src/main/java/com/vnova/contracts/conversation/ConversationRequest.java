package com.vnova.contracts.conversation;

import java.util.Map;

/**
 * Vendor-agnostic inbound conversation request.
 *
 * <p>
 * Pure Java — no Spring, no provider-specific annotations.
 * </p>
 *
 * @param sessionId   the session this message belongs to
 * @param userMessage the user's natural-language input
 * @param metadata    optional request-level metadata
 */
public record ConversationRequest(
        String sessionId,
        String userMessage,
        Map<String, Object> metadata) {
}
