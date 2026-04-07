package com.vnova.ai.llm.observability.events;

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

class LlmTraceEventFactoryTest {

    @Test
    void createsTraceEventWithMetadataOnly() {
        LlmTraceEventFactory factory = new LlmTraceEventFactory(
                Clock.fixed(Instant.parse("2026-03-10T10:00:00Z"), ZoneOffset.UTC)
        );

        LlmRequest request = new LlmRequest(
                "tenant-1",
                "session-1",
                "request-1",
                "intent_detection",
                "gemini-2.5-flash",
                "raw prompt secret",
                Map.of("endpoint", "/ai/intent")
        );

        PromptSanitizationResult sanitization = new PromptSanitizationResult(
                17,
                "sanitized prompt",
                Set.of("password"),
                SanitizationAction.REDACT,
                false
        );

        LlmResponse response = new LlmResponse(
                "gemini",
                "gemini-2.5-flash",
                "raw response secret",
                null,
                Map.of(),
                TokenUsage.of(
                        "gemini",
                        "gemini-2.5-flash",
                        5,
                        7,
                        12,
                        0,
                        0,
                        0,
                        new BigDecimal("0.00005000"),
                        Instant.parse("2026-03-10T10:00:00Z")
                ),
                "resp-1"
        );

        LlmTraceEvent event = factory.create(
                LlmTraceStage.LLM_PROVIDER_CALL_COMPLETED,
                LlmTraceStatus.SUCCESS,
                "corr-1",
                request,
                "gemini",
                "gemini-2.5-flash",
                sanitization,
                response,
                120L,
                null,
                false
        );

        assertThat(event.correlationId()).isEqualTo("corr-1");
        assertThat(event.stage()).isEqualTo("LLM_PROVIDER_CALL_COMPLETED");
        assertThat(event.status()).isEqualTo("SUCCESS");
        assertThat(event.promptTokens()).isEqualTo(5);
        assertThat(event.completionTokens()).isEqualTo(7);
        assertThat(event.totalTokens()).isEqualTo(12);
        assertThat(event.sanitizationRuleCount()).isEqualTo(1);
        assertThat(event.toString()).doesNotContain("raw prompt secret");
        assertThat(event.toString()).doesNotContain("raw response secret");
    }
}
