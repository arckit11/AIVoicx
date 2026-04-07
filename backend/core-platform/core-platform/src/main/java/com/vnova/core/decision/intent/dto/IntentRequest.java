package com.vnova.core.decision.intent.dto;

import java.util.Map;

/**
 * Raw structured intent response received by Core from the AI Platform.
 *
 * <p>This DTO is safe for JSON deserialization and contains only structured fields.</p>
 *
 * @param intentName  structured intent identifier
 * @param confidence  required confidence score (0.0-1.0 inclusive)
 * @param entities    structured entity payload (schema-flexible map)
 */
public record IntentRequest(
        String intentName,
        Double confidence,
        Map<String, Object> entities
) {
}

