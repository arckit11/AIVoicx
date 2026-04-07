package com.vnova.core.decision.routing;

import com.vnova.core.decision.intent.ambiguity.DecisionIntent;

/**
 * Deterministic decision routing boundary for Core.
 *
 * <p>Implementations must not perform reasoning, NLP, or execution. They must accept only
 * ambiguity-normalized intents (see {@link DecisionIntent}).</p>
 */
@FunctionalInterface
public interface DecisionRouter {

    RoutingResult route(DecisionIntent intent);
}

