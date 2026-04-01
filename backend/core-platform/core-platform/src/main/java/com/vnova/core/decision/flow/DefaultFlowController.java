package com.vnova.core.decision.flow;

import com.vnova.contracts.action.ActionType;
import com.vnova.core.decision.model.NormalizedIntent;
import org.springframework.stereotype.Component;

/**
 * Default deterministic flow controller for core decision orchestration.
 */
@Component
public class DefaultFlowController implements FlowController {

    @Override
    public FlowControlDecision evaluate(NormalizedIntent normalizedIntent) {
        if (normalizedIntent == null) {
            return FlowControlDecision.block("INTENT_MISSING", "NormalizedIntent must not be null");
        }

        Object blocked = normalizedIntent.metadata().get("flowBlocked");
        if (blocked instanceof Boolean isBlocked && isBlocked) {
            return FlowControlDecision.block("FLOW_BLOCKED_BY_METADATA", "Flow blocked by metadata policy");
        }

        if (normalizedIntent.actionType() == ActionType.GENERAL) {
            return FlowControlDecision.noExecution("GENERAL_NO_EXECUTION", "GENERAL action does not route to execution");
        }

        return FlowControlDecision.allow("DEFAULT_ALLOW");
    }
}

