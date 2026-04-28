package com.vnova.core.logging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import reactor.core.publisher.Mono;

@Service
public class AuditEventService {

    private static final Logger logger = LoggerFactory.getLogger(AuditEventService.class);
    private static final String DECISION_CATEGORY = "DECISION";
    private static final String ACTION_CATEGORY = "ACTION";
    private static final String DECISION_AGENT_ID = "core-decision-engine";
    private static final String ACTION_AGENT_ID = "platform-executor";
    private static final String ACTION_EVENT_TYPE = "EXECUTION_STEP_RECORDED";
    private static final String ACTION_STEP_NAME = "execution-step";

    private final AuditEventRepository repository;
    private final SensitivePayloadRedactor redactor;

    public AuditEventService(
            AuditEventRepository repository,
            SensitivePayloadRedactor redactor) {

        this.repository = repository;
        this.redactor = redactor;
    }

    public void recordDecisionEvent(
            String tenantId,
            String sessionId,
            String eventType,
            String status,
            String inputPayload,
            String outputPayload,
            String metadata) {
        recordDecisionEvent(
                null,
                tenantId,
                sessionId,
                null,
                eventType,
                status,
                inputPayload,
                outputPayload,
                metadata);
    }

    public void recordDecisionEvent(
            String executionId,
            String tenantId,
            String sessionId,
            String agentId,
            String eventType,
            String status,
            String inputPayload,
            String outputPayload,
            String metadata) {
        recordEventReactive(
                executionId,
                sessionId,
                tenantId,
                normalizeAgentId(agentId, DECISION_AGENT_ID),
                null,
                DECISION_CATEGORY,
                eventType,
                eventType,
                status,
                inputPayload,
                outputPayload,
                metadata)
                .subscribe();
    }

    public Mono<AuditEvent> recordDecisionEventReactive(
            String executionId,
            String tenantId,
            String sessionId,
            String agentId,
            String eventType,
            String status,
            String inputPayload,
            String outputPayload,
            String metadata) {
        return recordEventReactive(
                executionId,
                sessionId,
                tenantId,
                normalizeAgentId(agentId, DECISION_AGENT_ID),
                null,
                DECISION_CATEGORY,
                eventType,
                eventType,
                status,
                inputPayload,
                outputPayload,
                metadata);
    }

    public Mono<AuditEvent> recordActionEventReactive(
            String executionId,
            String sessionId,
            String agentId,
            String agentVersion,
            String stepName,
            String status,
            String inputPayload,
            String outputPayload,
            String metadata) {
        return recordEventReactive(
                executionId,
                sessionId,
                null,
                normalizeAgentId(agentId, ACTION_AGENT_ID),
                agentVersion,
                ACTION_CATEGORY,
                ACTION_EVENT_TYPE,
                stepName != null ? stepName : ACTION_STEP_NAME,
                status,
                inputPayload,
                outputPayload,
                metadata);
    }

    public void recordEvent(
            String executionId,
            String sessionId,
            String tenantId,
            String agentId,
            String agentVersion,
            String eventCategory,
            String eventType,
            String stepName,
            String status,
            String inputPayload,
            String outputPayload,
            String metadata) {
        recordEventReactive(
                executionId,
                sessionId,
                tenantId,
                agentId,
                agentVersion,
                eventCategory,
                eventType,
                stepName,
                status,
                inputPayload,
                outputPayload,
                metadata)
                .subscribe();
    }

    public Mono<AuditEvent> recordEventReactive(
            String executionId,
            String sessionId,
            String tenantId,
            String agentId,
            String agentVersion,
            String eventCategory,
            String eventType,
            String stepName,
            String status,
            String inputPayload,
            String outputPayload,
            String metadata) {

        String safeInput = redactor.redact(inputPayload);
        String safeOutput = redactor.redact(outputPayload);
        String resolvedAgentId = normalizeAgentId(agentId, defaultAgentIdForCategory(eventCategory));

        AuditEvent event = new AuditEvent(
                executionId,
                sessionId,
                tenantId,
                resolvedAgentId,
                agentVersion,
                eventCategory,
                eventType,
                stepName,
                status,
                safeInput,
                safeOutput,
                metadata
        );

        return repository.save(event)
                .doOnError(error -> logger.error(
                        "Failed to persist immutable audit event category={} type={} executionId={} sessionId={}",
                        eventCategory,
                        eventType,
                        executionId,
                        sessionId,
                        error))
                .onErrorResume(error -> Mono.empty());
    }

    private String normalizeAgentId(String agentId, String fallbackAgentId) {
        if (agentId == null || agentId.isBlank()) {
            return fallbackAgentId;
        }
        return agentId;
    }

    private String defaultAgentIdForCategory(String eventCategory) {
        return DECISION_CATEGORY.equals(eventCategory) ? DECISION_AGENT_ID : ACTION_AGENT_ID;
    }
}
