package com.vnova.ai.llm.usage;

import java.math.BigDecimal;
import java.time.Instant;

public record TokenUsage(
        String provider,
        String model,
        int promptTokens,
        int completionTokens,
        int totalTokens,
        int thoughtsTokens,
        int toolUsePromptTokens,
        int cachedContentTokens,
        BigDecimal estimatedCost,
        Instant capturedAt
) {
    public static TokenUsage of(
            String provider,
            String model,
            Integer promptTokens,
            Integer completionTokens,
            Integer totalTokens,
            Integer thoughtsTokens,
            Integer toolUsePromptTokens,
            Integer cachedContentTokens,
            BigDecimal estimatedCost,
            Instant capturedAt
    ) {
        return new TokenUsage(
                provider,
                model,
                defaultInt(promptTokens),
                defaultInt(completionTokens),
                defaultInt(totalTokens),
                defaultInt(thoughtsTokens),
                defaultInt(toolUsePromptTokens),
                defaultInt(cachedContentTokens),
                estimatedCost,
                capturedAt
        );
    }

    private static int defaultInt(Integer value) {
        return value == null ? 0 : value;
    }
}

