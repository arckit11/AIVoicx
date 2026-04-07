package com.vnova.core.decision.intent.ambiguity;

import java.util.Set;

import com.vnova.contracts.decision.intent.SupportedIntent;

/**
 * Result of deterministic ambiguity checks on a normalized intent.
 *
 * @param intent           the supported intent enum evaluated
 * @param ambiguous        whether routing must treat this intent as ambiguous
 * @param reasons          deterministic reasons for ambiguity (empty when not ambiguous)
 * @param missingEntities  required entity keys that were missing/blank (empty when none)
 */
public record AmbiguityEvaluation(
        SupportedIntent intent,
        boolean ambiguous,
        Set<AmbiguityReason> reasons,
        Set<String> missingEntities
) {
}

