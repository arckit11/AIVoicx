package com.vnova.core.decision.flow;

import com.vnova.core.decision.model.FlowStatus;

/**
 * Deterministic output of flow-control evaluation.
 */
public record FlowControlDecision(
        FlowStatus status,
        boolean allowExecution,
        String ruleCode,
        String message
) {
    public static FlowControlDecision allow(String ruleCode) {
        return new FlowControlDecision(FlowStatus.ALLOWED, true, ruleCode, null);
    }

    public static FlowControlDecision noExecution(String ruleCode, String message) {
        return new FlowControlDecision(FlowStatus.ALLOWED, false, ruleCode, message);
    }

    public static FlowControlDecision block(String ruleCode, String message) {
        return new FlowControlDecision(FlowStatus.BLOCKED, false, ruleCode, message);
    }
}

