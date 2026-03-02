package com.vnova.core.application;

import com.vnova.contracts.execution.ExecutionRequest;
import com.vnova.contracts.execution.ExecutionResponse;
import reactor.core.publisher.Mono;

/**
 * Client interface for communicating with the execution layer.
 */
public interface ExecutionClient {

    /**
     * Send an execution request and receive the result.
     */
    Mono<ExecutionResponse> execute(ExecutionRequest request);
}
