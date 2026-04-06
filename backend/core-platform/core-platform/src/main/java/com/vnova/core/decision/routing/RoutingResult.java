package com.vnova.core.decision.routing;

import java.time.Instant;
import java.util.Set;

import com.vnova.contracts.decision.intent.SupportedIntent;
import com.vnova.core.decision.intent.ambiguity.AmbiguityReason;
import com.vnova.core.decision.intent.event.RoutingDecisionOutcome;

/**
 * Deterministic routing result (observability/control-flow only).
 *
 * @param outcome          the routing decision outcome
 * @param action           the supported action/intent enum
 * @param confidence       confidence score (0.0-1.0)
 * @param decidedAt        timestamp when routing decision was made
 * @param ambiguityReasons ambiguity reasons when blocked (empty when routed)
 */
public record RoutingResult(
        RoutingDecisionOutcome outcome,
        SupportedIntent action,
        double confidence,
        Instant decidedAt,
        Set<AmbiguityReason> ambiguityReasons
) {
}

