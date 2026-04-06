package com.vnova.ai.llm.observability.logging;

import com.vnova.ai.llm.api.LlmRequest;
import com.vnova.ai.llm.api.LlmResponse;
import com.vnova.ai.llm.security.sanitization.PromptSanitizationResult;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;

@Component
public class LlmLogMetadataMapper {

    private final Clock clock;

    public LlmLogMetadataMapper(Clock clock) {
        this.clock = clock;
    }

    public LlmLogMetadata map(
            String eventName,
            LlmRequest request,
            String correlationId,
            String provider,
            String model,
            PromptSanitizationResult sanitizationResult,
            LlmResponse response,
            Long latencyMs,
            boolean blocked,
            String status,
            String errorCode
    ) {
        String prompt = sanitizationResult != null
                ? sanitizationResult.sanitizedPrompt()
                : request.prompt() == null ? "" : request.prompt();

        String responseText = response == null || response.responseText() == null
                ? ""
                : response.responseText();

        Integer promptLength = sanitizationResult != null
                ? sanitizationResult.originalLength()
                : prompt.length();
        Integer responseLength = response == null ? null : responseText.length();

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
                ? 0
                : sanitizationResult.triggeredRules().size();
        String sanitizationAction = sanitizationResult == null
                ? null
                : sanitizationResult.actionTaken().name();

        String promptHash = sanitizationResult == null ? null : hash(prompt);

        return new LlmLogMetadata(
                eventName,
                request.tenantId(),
                request.sessionId(),
                request.requestId(),
                correlationId,
                provider,
                model,
                request.useCase(),
                extractEndpoint(request.metadata()),
                promptLength,
                responseLength,
                latencyMs,
                promptTokens,
                completionTokens,
                totalTokens,
                blocked,
                sanitizationRuleCount,
                sanitizationAction,
                promptHash,
                response == null ? null : hash(responseText),
                status,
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

    private String hash(String text) {
        String value = text == null ? "" : text;
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(bytes.length * 2);
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is unavailable", ex);
        }
    }
}
