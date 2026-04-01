package com.vnova.core.decision.intent.ambiguity;

import java.time.Instant;
import java.util.Objects;

import com.vnova.core.decision.intent.NormalizedIntent;

/**
 * Standardized representation of an ambiguous intent.
 *
 * <p>Preserves the original normalized intent plus deterministic ambiguity metadata so downstream
 * control flow can safely produce a clarification/unknown/safe-fallback outcome without executing actions.</p>
 *
 * @param original  the original normalized intent
 * @param evaluation ambiguity evaluation (reasons, missing entities)
 * @param flaggedAt timestamp when ambiguity was flagged (metadata only)
 */
public record AmbiguousIntent(
        NormalizedIntent original,
        AmbiguityEvaluation evaluation,
        Instant flaggedAt
) implements DecisionIntent {
    public AmbiguousIntent {
        Objects.requireNonNull(original, "original must not be null");
        Objects.requireNonNull(evaluation, "evaluation must not be null");
        Objects.requireNonNull(flaggedAt, "flaggedAt must not be null");
    }
}

