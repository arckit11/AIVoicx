package com.vnova.core.decision.intent.ambiguity;

/**
 * Deterministic decision-layer input produced after normalization and ambiguity evaluation.
 *
 * <p>The Decision Engine should accept this type (not raw AI payloads) so ambiguous intents
 * can be handled via standardized, non-executing control flow.</p>
 */
public sealed interface DecisionIntent permits RoutableIntent, AmbiguousIntent {
}

