package com.vnova.core.decision.execution;

import java.util.Map;

import org.springframework.stereotype.Service;

import com.vnova.contracts.execution.ExecutionResponse;

/**
 * Default stub implementation of ExecutionGateway for bootstrap purposes.
 * TODO: Implement actual execution logic.
 */
@Service
public class DefaultExecutionGateway implements ExecutionGateway {

    @Override
    public ExecutionResponse execute(ExecutionCommand command) {
        // Stub implementation - returns successful response
        return new ExecutionResponse(
            true,
            "Execution completed (stub implementation)",
            Map.of()
        );
    }
}
