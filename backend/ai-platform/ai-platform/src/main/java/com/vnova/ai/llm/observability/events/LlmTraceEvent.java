package com.vnova.ai.llm.observability.events;

import java.time.Instant;

public record LlmTraceEvent(
        String eventType,
        String schemaVersion,
        String correlationId,
        String requestId,
        String sessionId,
        String tenantId,
        String provider,
        String model,
        String useCase,
        String endpoint,
        String stage,
        String status,
        boolean blockedFlag,
        Long latencyMs,
        Integer promptTokens,
        Integer completionTokens,
        Integer totalTokens,
        Integer sanitizationRuleCount,
        String sanitizationAction,
        String errorCode,
        Instant timestamp
) {
}
