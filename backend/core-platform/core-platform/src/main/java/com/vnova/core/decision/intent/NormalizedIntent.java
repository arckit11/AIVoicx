package com.vnova.core.decision.intent;

import java.time.Instant;
import java.util.Map;

import com.vnova.contracts.decision.intent.SupportedIntent;

/**
 * Deterministic, immutable intent representation used by the Decision Engine.
 *
 * <p>Downstream components must never receive raw AI payloads. Only this normalized object (or later-stage
 * derivatives) should be routed/executed.</p>
 *
 * @param action          the strict, supported action enum
 * @param confidence      confidence score (0.0-1.0)
 * @param interpretedAt   timestamp when Core interpreted the intent for routing
 * @param payload         schema-flexible, normalized payload map (deeply immutable; map keys are deterministic order)
 */
public record NormalizedIntent(
        SupportedIntent action,
        double confidence,
        Instant interpretedAt,
        Map<String, Object> payload
) {
}
