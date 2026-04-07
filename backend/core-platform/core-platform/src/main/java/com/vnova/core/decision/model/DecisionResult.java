package com.vnova.core.decision.model;

import com.vnova.contracts.action.ActionType;
import com.vnova.contracts.execution.ExecutionResponse;

import java.time.Instant;

/**
 * Structured deterministic output of decision orchestration.
 */
public record DecisionResult(
        String requestId,
        String tenantId,
        String sessionId,
        ActionType actionType,
        ValidationStatus validationStatus,
        FlowStatus flowStatus,
        ExecutionStatus executionStatus,
        DecisionStatus decisionStatus,
        boolean routedToExecution,
        String errorCode,
        String errorMessage,
        ExecutionResponse executionResponse,
        Instant decidedAt
) {
}

