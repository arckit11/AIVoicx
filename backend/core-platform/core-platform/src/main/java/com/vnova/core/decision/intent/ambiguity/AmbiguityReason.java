package com.vnova.core.decision.intent.ambiguity;

/**
 * Deterministic reasons why a normalized intent is considered ambiguous for routing.
 */
public enum AmbiguityReason {
    UNSUPPORTED_INTENT,
    LOW_CONFIDENCE,
    MISSING_REQUIRED_ENTITIES,
    INVALID_REQUIRED_ENTITY_VALUE
}

