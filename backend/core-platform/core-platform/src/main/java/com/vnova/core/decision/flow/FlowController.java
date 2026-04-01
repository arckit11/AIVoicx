package com.vnova.core.decision.flow;

import com.vnova.core.decision.model.NormalizedIntent;

/**
 * Applies deterministic flow-control rules after validation and before execution.
 */
@FunctionalInterface
public interface FlowController {

    FlowControlDecision evaluate(NormalizedIntent normalizedIntent);
}

