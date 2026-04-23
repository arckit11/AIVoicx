package com.vnova.core.logging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import reactor.core.publisher.Mono;

@Service
public class ExecutionStepLogger {

    private static final Logger logger = LoggerFactory.getLogger(ExecutionStepLogger.class);

    private final ExecutionStepLogRepository repository;
    private final SensitivePayloadRedactor redactor;

    public ExecutionStepLogger(
            ExecutionStepLogRepository repository,
            SensitivePayloadRedactor redactor) {

        this.repository = repository;
        this.redactor = redactor;
    }

    public ExecutionStepLog logStep(
            String executionId,
            String sessionId,
            String agentId,
            int stepNumber,
            String stepName,
            String status,
            String inputPayload,
            String outputPayload,
            String errorMessage) {
        return logStepReactive(
                executionId,
                sessionId,
                agentId,
                stepNumber,
                stepName,
                status,
                inputPayload,
                outputPayload,
                errorMessage).block();
    }

    public ExecutionStepLog logStep(
            String executionId,
            String sessionId,
            String agentId,
            String agentVersion,
            int stepNumber,
            String stepName,
            String status,
            String inputPayload,
            String outputPayload,
            String errorMessage) {
        return logStepReactive(
                executionId,
                sessionId,
                agentId,
                agentVersion,
                stepNumber,
                stepName,
                status,
                inputPayload,
                outputPayload,
                errorMessage).block();
    }

    public Mono<ExecutionStepLog> logStepReactive(
            String executionId,
            String sessionId,
            String agentId,
            int stepNumber,
            String stepName,
            String status,
            String inputPayload,
            String outputPayload,
            String errorMessage) {
        return logStepReactive(
                executionId,
                sessionId,
                agentId,
                null,
                stepNumber,
                stepName,
                status,
                inputPayload,
                outputPayload,
                errorMessage);
    }

    public Mono<ExecutionStepLog> logStepReactive(
            String executionId,
            String sessionId,
            String agentId,
            String agentVersion,
            int stepNumber,
            String stepName,
            String status,
            String inputPayload,
            String outputPayload,
            String errorMessage) {

        String safeInput = redactor.redact(inputPayload != null ? inputPayload : "");
        String safeOutput = redactor.redact(outputPayload != null ? outputPayload : "");

        ExecutionStepLog log = new ExecutionStepLog(
                executionId,
                sessionId,
                agentId,
                agentVersion,
                stepNumber,
                stepName,
                status,
                safeInput,
                safeOutput,
                errorMessage);

        return repository.save(log)
                .doOnError(error -> logger.error(
                        "Failed to persist execution step {} for execution {}",
                        stepName,
                        executionId,
                        error));
    }
}
