package com.vnova.core.application;

import com.vnova.contracts.execution.ExecutionRequest;
import com.vnova.contracts.execution.ExecutionResponse;
import org.springframework.stereotype.Component;

/**
 * Stub ExecutionClient — returns a placeholder response.
 * Replace with a real WebClient-based implementation when the execution layer
 * is ready.
 */
@Component
public class StubExecutionClient implements ExecutionClient {

    @Override
    public ExecutionResponse execute(ExecutionRequest request) {
        return ExecutionResponse.success("stub", java.util.Map.of());
    }
}
