package com.vnova.core.logging;

import org.springframework.stereotype.Service;

@Service
public class AuditEventService {

    private final AuditEventRepository repository;
    private final SensitivePayloadRedactor redactor;

    public AuditEventService(
            AuditEventRepository repository,
            SensitivePayloadRedactor redactor) {

        this.repository = repository;
        this.redactor = redactor;
    }

    public void recordEvent(
            String executionId,
            String sessionId,
            String agentId,
            String stepName,
            String status,
            String inputPayload,
            String outputPayload,
            String metadata) {

        String safeInput = redactor.redact(inputPayload);
        String safeOutput = redactor.redact(outputPayload);

        AuditEvent event = new AuditEvent(
                executionId,
                sessionId,
                agentId,
                stepName,
                status,
                safeInput,
                safeOutput,
                metadata
        );

        repository.save(event);
    }
}