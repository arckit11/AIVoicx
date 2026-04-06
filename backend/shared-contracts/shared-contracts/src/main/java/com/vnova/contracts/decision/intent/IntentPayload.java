package com.vnova.contracts.decision.intent;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Structured intent contract emitted by the AI Platform and consumed by Core.
 *
 * <p>This payload is intentionally schema-flexible for {@code entities} so the AI Platform can
 * evolve extracted entity shapes without requiring Core to perform any natural language parsing.</p>
 *
 * @param intentName  canonical intent identifier (e.g. {@code "checkout.start"})
 * @param confidence  required confidence score for the chosen intent (0.0-1.0 inclusive)
 * @param entities    extracted entities keyed by entity name; values may be primitives, lists, or nested maps
 */
public record IntentPayload(
        String intentName,
        Double confidence,
        Map<String, Object> entities
) {
    public IntentPayload {
        entities = entities == null
                ? Map.of()
                : Collections.unmodifiableMap(new LinkedHashMap<>(entities));
    }
}
