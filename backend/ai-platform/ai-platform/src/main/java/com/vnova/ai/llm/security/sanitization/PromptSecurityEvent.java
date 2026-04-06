package com.vnova.ai.llm.security.sanitization;

import java.time.Instant;
import java.util.Set;

public record PromptSecurityEvent(
        String eventType,
        String tenantId,
        String sessionId,
        String requestId,
        String provider,
        String model,
        String useCase,
        String endpoint,
        int originalLength,
        int sanitizedLength,
        Set<String> triggeredRules,
        SanitizationAction action,
        boolean blocked,
        Instant timestamp,
        String schemaVersion
) {
    public static PromptSecurityEvent from(
            String eventType,
            String tenantId,
            String sessionId,
            String requestId,
            String provider,
            String model,
            String useCase,
            String endpoint,
            PromptSanitizationResult result,
            Instant timestamp
    ) {
        return new PromptSecurityEvent(
                eventType,
                tenantId,
                sessionId,
                requestId,
                provider,
                model,
                useCase,
                endpoint,
                result.originalLength(),
                result.sanitizedPrompt().length(),
                result.triggeredRules(),
                result.actionTaken(),
                result.blocked(),
                timestamp,
                "v1"
        );
    }
}
