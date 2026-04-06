package com.vnova.ai.llm.observability.logging;

import com.vnova.ai.llm.api.LlmRequest;
import com.vnova.ai.llm.api.LlmResponse;
import com.vnova.ai.llm.security.sanitization.PromptSanitizationResult;
import com.vnova.ai.llm.security.sanitization.SanitizationAction;
import com.vnova.ai.llm.usage.TokenUsage;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class LlmLogMetadataMapperTest {

    @Test
    void mapsOnlySafeMetadataWithoutRawPromptOrResponse() {
        LlmLogMetadataMapper mapper = new LlmLogMetadataMapper(
                Clock.fixed(Instant.parse("2026-03-10T10:00:00Z"), ZoneOffset.UTC)
        );

        String rawPrompt = "my password=secret123";
        String rawResponse = "bearer token abc123";

        LlmRequest request = new LlmRequest(
                "tenant-1",
                "session-1",
                "request-1",
                "intent_detection",
                "gemini-2.5-flash",
                rawPrompt,
                Map.of("endpoint", "/ai/intent")
        );

        PromptSanitizationResult sanitizationResult = new PromptSanitizationResult(
                rawPrompt.length(),
                "my [REDACTED]",
                Set.of("password"),
                SanitizationAction.REDACT,
                false
        );

        LlmResponse response = new LlmResponse(
                "gemini",
                "gemini-2.5-flash",
                rawResponse,
                null,
                Map.of(),
                TokenUsage.of(
                        "gemini",
                        "gemini-2.5-flash",
                        10,
                        15,
                        25,
                        0,
                        0,
                        0,
                        new BigDecimal("0.00010000"),
                        Instant.parse("2026-03-10T10:00:00Z")
                ),
                "resp-1"
        );

        LlmLogMetadata metadata = mapper.map(
                LogEventNames.LLM_PROVIDER_CALL_COMPLETED,
                request,
                "corr-1",
                "gemini",
                "gemini-2.5-flash",
                sanitizationResult,
                response,
                123L,
                false,
                "SUCCESS",
                null
        );

        assertThat(metadata.eventName()).isEqualTo(LogEventNames.LLM_PROVIDER_CALL_COMPLETED);
        assertThat(metadata.correlationId()).isEqualTo("corr-1");
        assertThat(metadata.promptLength()).isEqualTo(rawPrompt.length());
        assertThat(metadata.responseLength()).isEqualTo(rawResponse.length());
        assertThat(metadata.promptTokens()).isEqualTo(10);
        assertThat(metadata.completionTokens()).isEqualTo(15);
        assertThat(metadata.totalTokens()).isEqualTo(25);
        assertThat(metadata.sanitizationRuleCount()).isEqualTo(1);

        assertThat(metadata.toString()).doesNotContain(rawPrompt);
        assertThat(metadata.toString()).doesNotContain(rawResponse);
        assertThat(metadata.promptHash()).isNotBlank();
        assertThat(metadata.responseHash()).isNotBlank();
    }

    @Test
    void doesNotHashRawPromptBeforeSanitization() {
        LlmLogMetadataMapper mapper = new LlmLogMetadataMapper(
                Clock.fixed(Instant.parse("2026-03-10T10:00:00Z"), ZoneOffset.UTC)
        );

        LlmRequest request = new LlmRequest(
                "tenant-1",
                "session-1",
                "request-1",
                "intent_detection",
                "gemini-2.5-flash",
                "raw prompt with password=abc123",
                Map.of("endpoint", "/ai/intent")
        );

        LlmLogMetadata metadata = mapper.map(
                LogEventNames.LLM_REQUEST_RECEIVED,
                request,
                "corr-1",
                "gemini",
                "gemini-2.5-flash",
                null,
                null,
                null,
                false,
                "STARTED",
                null
        );

        assertThat(metadata.promptHash()).isNull();
    }
}
