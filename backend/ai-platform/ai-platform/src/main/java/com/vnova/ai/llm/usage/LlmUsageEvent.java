package com.vnova.ai.llm.usage;

import java.math.BigDecimal;
import java.time.Instant;

public record LlmUsageEvent(
        String eventType,
        String tenantId,
        String sessionId,
        String requestId,
        String endpoint,
        String useCase,
        String provider,
        String model,
        int promptTokens,
        int completionTokens,
        int totalTokens,
        int thoughtsTokens,
        int toolUsePromptTokens,
        int cachedContentTokens,
        BigDecimal estimatedCost,
        Instant timestamp,
        String schemaVersion
) {
    public static LlmUsageEvent of(
            String tenantId,
            String sessionId,
            String requestId,
            String endpoint,
            String useCase,
            TokenUsage usage
    ) {
        return new LlmUsageEvent(
                "LLM_USAGE",
                tenantId,
                sessionId,
                requestId,
                endpoint,
                useCase,
                usage.provider(),
                usage.model(),
                usage.promptTokens(),
                usage.completionTokens(),
                usage.totalTokens(),
                usage.thoughtsTokens(),
                usage.toolUsePromptTokens(),
                usage.cachedContentTokens(),
                usage.estimatedCost(),
                usage.capturedAt(),
                "v1"
        );
    }
}

