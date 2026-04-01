package com.vnova.core.decision.model;

/**
 * Final status of decision orchestration.
 */
public enum DecisionStatus {
    REJECTED,
    FLOW_BLOCKED,
    NO_ACTION,
    EXECUTED,
    EXECUTION_FAILED
}

