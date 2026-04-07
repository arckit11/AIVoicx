package com.vnova.contracts.conversation;

import com.vnova.contracts.action.ActionType;

import java.util.List;
import java.util.Map;

/**
 * Vendor-agnostic response from the AI reasoning layer.
 *
 * <p>
 * Contains the assistant's message, the resolved action, extracted
 * parameters, and optional context/metadata for downstream processing.
 * </p>
 *
 * <p>Pure Java — no Spring, no provider-specific annotations.</p>
 *
 * @param message      the assistant's natural-language reply
 * @param actionType   the action the AI decided to take
 * @param parameters   extracted parameters for the action (e.g. query, productId)
 * @param context      contextual data to carry forward into memory
 * @param metadata     extra metadata about the reasoning step
 * @param suggestions  follow-up suggestions for the user
 * @param confidence   model confidence in the chosen action (0.0–1.0)
 */
public record AiResponse(
        String message,
        ActionType actionType,
        Map<String, Object> parameters,
        Map<String, Object> context,
        Map<String, Object> metadata,
        List<String> suggestions,
        double confidence) {
}
