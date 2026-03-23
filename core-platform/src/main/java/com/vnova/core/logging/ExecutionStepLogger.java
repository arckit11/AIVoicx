package com.vnova.core.logging;

import org.springframework.stereotype.Service;

@Service
public class ExecutionStepLogger {

    private final ExecutionStepLogRepository repository;
    private final SensitivePayloadRedactor redactor;

    public ExecutionStepLogger(
            ExecutionStepLogRepository repository,
            SensitivePayloadRedactor redactor) {

        this.repository = repository;
        this.redactor = redactor;
    }

    public void logStep(
            String executionId,
            String sessionId,
            String agentId,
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
                stepNumber,
                stepName,
                status,
                safeInput,
                safeOutput,
                errorMessage
        );

        repository.save(log);
    }
}