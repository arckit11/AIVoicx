package com.vnova.ai.llm.observability.events;

import com.vnova.ai.llm.api.LlmRequest;
import com.vnova.ai.llm.api.LlmResponse;
import com.vnova.ai.llm.security.sanitization.PromptSanitizationResult;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.Map;

@Component
public class LlmTraceEventFactory {

    private final Clock clock;

    public LlmTraceEventFactory(Clock clock) {
        this.clock = clock;
    }

    public LlmTraceEvent create(
            LlmTraceStage stage,
            LlmTraceStatus status,
            String correlationId,
            LlmRequest request,
            String provider,
            String model,
            PromptSanitizationResult sanitizationResult,
            LlmResponse response,
            Long latencyMs,
            String errorCode,
            boolean blockedFlag
    ) {
        Integer promptTokens = response == null || response.tokenUsage() == null
                ? null
                : response.tokenUsage().promptTokens();
        Integer completionTokens = response == null || response.tokenUsage() == null
                ? null
                : response.tokenUsage().completionTokens();
        Integer totalTokens = response == null || response.tokenUsage() == null
                ? null
                : response.tokenUsage().totalTokens();

        Integer sanitizationRuleCount = sanitizationResult == null
                ? null
                : sanitizationResult.triggeredRules().size();
        String sanitizationAction = sanitizationResult == null
                ? null
                : sanitizationResult.actionTaken().name();

        return new LlmTraceEvent(
                "LLM_TRACE",
                "v1",
                correlationId,
                request.requestId(),
                request.sessionId(),
                request.tenantId(),
                provider,
                model,
                request.useCase(),
                extractEndpoint(request.metadata()),
                stage.name(),
                status.name(),
                blockedFlag,
                latencyMs,
                promptTokens,
                completionTokens,
                totalTokens,
                sanitizationRuleCount,
                sanitizationAction,
                errorCode,
                Instant.now(clock)
        );
    }

    private String extractEndpoint(Map<String, Object> metadata) {
        if (metadata == null) {
            return "unknown";
        }
        return String.valueOf(metadata.getOrDefault("endpoint", "unknown"));
    }
}
