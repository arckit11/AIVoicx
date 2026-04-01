package com.vnova.ai.llm.audit;

import java.time.Instant;

public record LlmAuditEvent(
        String eventType,
        String schemaVersion,
        String auditId,
        String tenantId,
        String sessionId,
        String requestId,
        String correlationId,
        String provider,
        String model,
        String useCase,
        String endpoint,
        String status,
        boolean blocked,
        String sanitizationAction,
        String sanitizationRules,
        String tokenUsageReference,
        String errorType,
        Instant timestamp
) {
    public static LlmAuditEvent from(LlmAuditRecord record) {
        return new LlmAuditEvent(
                "LLM_AUDIT",
                record.getSchemaVersion(),
                record.getAuditId().toString(),
                record.getTenantId(),
                record.getSessionId(),
                record.getRequestId(),
                record.getCorrelationId(),
                record.getProvider(),
                record.getModel(),
                record.getUseCase(),
                record.getEndpoint(),
                record.getStatus().name(),
                record.isBlocked(),
                record.getSanitizationAction(),
                record.getSanitizationRules(),
                record.getTokenUsageReference(),
                record.getErrorType(),
                record.getEventTimestamp()
        );
    }
}
