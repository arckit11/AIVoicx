package com.vnova.ai.llm.observability.logging;

import java.time.Instant;

public record LlmLogMetadata(
        String eventName,
        String tenantId,
        String sessionId,
        String requestId,
        String correlationId,
        String provider,
        String model,
        String useCase,
        String endpoint,
        Integer promptLength,
        Integer responseLength,
        Long latencyMs,
        Integer promptTokens,
        Integer completionTokens,
        Integer totalTokens,
        Boolean blockedFlag,
        Integer sanitizationRuleCount,
        String sanitizationAction,
        String promptHash,
        String responseHash,
        String status,
        String errorCode,
        Instant timestamp
) {
}
