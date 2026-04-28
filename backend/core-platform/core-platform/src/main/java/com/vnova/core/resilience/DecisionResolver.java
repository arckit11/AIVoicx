package com.vnova.core.resilience;

import com.vnova.core.logging.AuditEventService;
import com.vnova.core.logging.ExecutionStepLogger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

@Service
public class DecisionResolver {

    private final ExecutionStepLogger logger;
    private final AuditEventService auditEventService;

    public DecisionResolver(ExecutionStepLogger logger) {
        this(logger, null);
    }

    @Autowired
    public DecisionResolver(ExecutionStepLogger logger, AuditEventService auditEventService) {
        this.logger = logger;
        this.auditEventService = auditEventService;
    }

    public <T> T resolveWithFallback(
            String executionId,
            String sessionId,
            String agentId,
            int stepNumber,
            String stepName,
            T primaryResult,
            T fallbackResult) {

        if (primaryResult != null) {
            String resolvedStepName = stepName + "_PRIMARY_SUCCESS";
            logger.logStep(
                    executionId,
                    sessionId,
                    agentId,
                    stepNumber,
                    resolvedStepName,
                    "SUCCESS",
                    null,
                    primaryResult.toString(),
                    null
            );
            recordDecisionAudit(
                    executionId,
                    sessionId,
                    agentId,
                    resolvedStepName,
                    "SUCCESS",
                    null,
                    primaryResult.toString(),
                    "decision=PRIMARY");
            return primaryResult;
        }

        // fallback triggered
        String resolvedStepName = stepName + "_FALLBACK_TRIGGERED";
        logger.logStep(
                executionId,
                sessionId,
                agentId,
                stepNumber,
                resolvedStepName,
                "FALLBACK",
                null,
                fallbackResult != null ? fallbackResult.toString() : null,
                "Primary decision failed, fallback used"
        );
        recordDecisionAudit(
                executionId,
                sessionId,
                agentId,
                resolvedStepName,
                "FALLBACK",
                null,
                fallbackResult != null ? fallbackResult.toString() : null,
                "decision=FALLBACK, reason=Primary decision failed");

        return fallbackResult;
    }

    public <T> Mono<T> resolveWithFallbackReactive(
            String executionId,
            String sessionId,
            String agentId,
            int stepNumber,
            String stepName,
            T primaryResult,
            T fallbackResult) {

        if (primaryResult != null) {
            String resolvedStepName = stepName + "_PRIMARY_SUCCESS";
            return logger.logStepReactive(
                            executionId,
                            sessionId,
                            agentId,
                            stepNumber,
                            resolvedStepName,
                            "SUCCESS",
                            null,
                            primaryResult.toString(),
                            null)
                    .then(recordDecisionAuditReactive(
                            executionId,
                            sessionId,
                            agentId,
                            resolvedStepName,
                            "SUCCESS",
                            null,
                            primaryResult.toString(),
                            "decision=PRIMARY"))
                    .thenReturn(primaryResult);
        }

        String resolvedStepName = stepName + "_FALLBACK_TRIGGERED";
        return logger.logStepReactive(
                        executionId,
                        sessionId,
                        agentId,
                        stepNumber,
                        resolvedStepName,
                        "FALLBACK",
                        null,
                        fallbackResult != null ? fallbackResult.toString() : null,
                        "Primary decision failed, fallback used")
                .then(recordDecisionAuditReactive(
                        executionId,
                        sessionId,
                        agentId,
                        resolvedStepName,
                        "FALLBACK",
                        null,
                        fallbackResult != null ? fallbackResult.toString() : null,
                        "decision=FALLBACK, reason=Primary decision failed"))
                .thenReturn(fallbackResult);
    }

    public boolean shouldApplyFallback(FailureType emptyResponse) {
        if (emptyResponse == null) {
            return false;
        }

        return switch (emptyResponse) {
            case TRANSIENT, EMPTY_RESPONSE, TIMEOUT, NETWORK_ERROR, RATE_LIMIT, UNKNOWN -> true;
            case PERMANENT -> false;
        };
    }

    private void recordDecisionAudit(
            String executionId,
            String sessionId,
            String agentId,
            String eventType,
            String status,
            String inputPayload,
            String outputPayload,
            String metadata) {
        if (auditEventService == null) {
            return;
        }

        auditEventService.recordDecisionEvent(
                executionId,
                null,
                sessionId,
                agentId,
                eventType,
                status,
                inputPayload,
                outputPayload,
                metadata);
    }

    private Mono<Void> recordDecisionAuditReactive(
            String executionId,
            String sessionId,
            String agentId,
            String eventType,
            String status,
            String inputPayload,
            String outputPayload,
            String metadata) {
        if (auditEventService == null) {
            return Mono.empty();
        }

        return auditEventService.recordDecisionEventReactive(
                        executionId,
                        null,
                        sessionId,
                        agentId,
                        eventType,
                        status,
                        inputPayload,
                        outputPayload,
                        metadata)
                .then();
    }
}
