package com.vnova.core.decision.intent;

import java.util.Map;

import com.vnova.contracts.decision.intent.SupportedIntent;

/**
 * Deterministic, validated representation of an AI-provided intent for downstream routing and normalization.
 *
 * @param rawIntentName the raw structured intent name received from the AI platform (may be blank)
 * @param intent        the strict, supported intent enum derived from {@code rawIntentName}
 * @param confidence    normalized confidence score (0.0-1.0)
 * @param entities      immutable entity map (schema-flexible)
 */
public record ParsedIntent(
        String rawIntentName,
        SupportedIntent intent,
        double confidence,
        Map<String, Object> entities
) {
    public boolean isSupported() {
        return intent != null && intent.isSupported();
    }
}

