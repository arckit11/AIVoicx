package com.vnova.core.decision.intent.ambiguity;

import java.util.Objects;

import com.vnova.core.decision.intent.NormalizedIntent;

/**
 * Wrapper indicating the intent is safe to route (not ambiguous).
 */
public record RoutableIntent(NormalizedIntent intent) implements DecisionIntent {
    public RoutableIntent {
        Objects.requireNonNull(intent, "intent must not be null");
    }
}

