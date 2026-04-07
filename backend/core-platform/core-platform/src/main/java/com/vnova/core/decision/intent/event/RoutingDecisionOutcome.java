package com.vnova.core.decision.intent.event;

/**
 * Deterministic outcomes of decision routing (observability only).
 */
public enum RoutingDecisionOutcome {
    ROUTED,
    BLOCKED_AMBIGUOUS,
    REJECTED_UNSUPPORTED
}

