package com.vnova.core.decision.execution;

import com.vnova.contracts.execution.ExecutionResponse;

/**
 * Core-to-execution routing abstraction.
 */
@FunctionalInterface
public interface ExecutionGateway {

    ExecutionResponse execute(ExecutionCommand command);
}

