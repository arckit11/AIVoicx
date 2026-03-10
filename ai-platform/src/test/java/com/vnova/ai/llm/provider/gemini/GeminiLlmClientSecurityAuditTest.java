package com.vnova.ai.llm.provider.gemini;

import com.vnova.ai.config.LlmProperties;
import com.vnova.ai.llm.api.LlmRequest;
import com.vnova.ai.llm.api.LlmResponse;
import com.vnova.ai.llm.audit.LlmAuditService;
import com.vnova.ai.llm.security.sanitization.PromptBlockedException;
import com.vnova.ai.llm.security.sanitization.PromptSanitizationResult;
import com.vnova.ai.llm.security.sanitization.PromptSanitizer;
import com.vnova.ai.llm.security.sanitization.SanitizationAction;
import com.vnova.ai.llm.usage.LlmUsageService;
import com.vnova.ai.llm.usage.TokenUsage;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GeminiLlmClientSecurityAuditTest {

    @Test
    void blockedPrompt_doesNotCallProvider() {
        GeminiApiClient apiClient = mock(GeminiApiClient.class);
        GeminiUsageMapper usageMapper = mock(GeminiUsageMapper.class);
        LlmUsageService usageService = mock(LlmUsageService.class);
        LlmProperties properties = llmProperties();
        PromptSanitizer sanitizer = mock(PromptSanitizer.class);
        LlmAuditService auditService = mock(LlmAuditService.class);

        GeminiLlmClient client = new GeminiLlmClient(
                apiClient,
                usageMapper,
                usageService,
                properties,
                sanitizer,
                auditService
        );

        LlmRequest request = request("Authorization: Bearer super-secret");
        when(sanitizer.sanitize(request, "gemini", "gemini-2.5-flash"))
                .thenReturn(new PromptSanitizationResult(
                        request.prompt().length(),
                        "[REDACTED]",
                        Set.of("bearer_token"),
                        SanitizationAction.BLOCK,
                        true
                ));

        assertThatThrownBy(() -> client.generate(request))
                .isInstanceOf(PromptBlockedException.class)
                .hasMessageContaining("blocked");

        verify(apiClient, never()).generateContent(any(), any());
        verify(usageService, never()).capture(any(), any());
        verify(auditService).captureRequestBlocked(eq(request), eq("gemini"), eq("gemini-2.5-flash"), any());
    }

    @Test
    void normalPrompt_keepsExistingFlowAndCapturesAudit() {
        GeminiApiClient apiClient = mock(GeminiApiClient.class);
        GeminiUsageMapper usageMapper = mock(GeminiUsageMapper.class);
        LlmUsageService usageService = mock(LlmUsageService.class);
        LlmProperties properties = llmProperties();
        PromptSanitizer sanitizer = mock(PromptSanitizer.class);
        LlmAuditService auditService = mock(LlmAuditService.class);

        GeminiLlmClient client = new GeminiLlmClient(
                apiClient,
                usageMapper,
                usageService,
                properties,
                sanitizer,
                auditService
        );

        LlmRequest request = request("hello world");
        PromptSanitizationResult sanitizationResult = new PromptSanitizationResult(
                11,
                "hello world",
                Set.of(),
                SanitizationAction.ALLOW,
                false
        );
        when(sanitizer.sanitize(request, "gemini", "gemini-2.5-flash")).thenReturn(sanitizationResult);

        GeminiDtos.GeminiGenerateResponse raw = new GeminiDtos.GeminiGenerateResponse();
        raw.responseId = "resp-1";
        GeminiDtos.Candidate candidate = new GeminiDtos.Candidate();
        candidate.content = new GeminiDtos.Content();
        GeminiDtos.Part part = new GeminiDtos.Part();
        part.text = "model-response";
        candidate.content.parts = java.util.List.of(part);
        raw.candidates = java.util.List.of(candidate);

        when(apiClient.generateContent("gemini-2.5-flash", "hello world")).thenReturn(raw);
        TokenUsage usage = sampleUsage();
        when(usageMapper.map("gemini-2.5-flash", raw.usageMetadata)).thenReturn(usage);
        doNothing().when(usageService).capture(any(), any());

        LlmResponse response = client.generate(request);

        assertThat(response.provider()).isEqualTo("gemini");
        assertThat(response.model()).isEqualTo("gemini-2.5-flash");
        assertThat(response.responseText()).isEqualTo("model-response");
        assertThat(response.actionEnum()).isNull();
        assertThat(response.actionPayload()).isEqualTo(Map.of());
        assertThat(response.tokenUsage()).isEqualTo(usage);
        assertThat(response.rawResponseId()).isEqualTo("resp-1");

        verify(apiClient).generateContent("gemini-2.5-flash", "hello world");
        verify(usageService).capture(eq(request), any(LlmResponse.class));
        verify(auditService).captureRequestReceived(eq(request), eq("gemini"), eq("gemini-2.5-flash"));
        verify(auditService).capturePromptSanitized(eq(request), eq("gemini"), eq("gemini-2.5-flash"), eq(sanitizationResult));
        verify(auditService).captureProviderCallStarted(eq(request), eq("gemini"), eq("gemini-2.5-flash"), eq(sanitizationResult));
        verify(auditService).captureProviderResponse(eq(request), eq("gemini"), eq("gemini-2.5-flash"), eq(sanitizationResult), eq("request-1"));
        verify(auditService, never()).captureProviderFailure(any(), any(), any(), any(), any());
    }

    @Test
    void providerFailure_isAuditedAndPropagated() {
        GeminiApiClient apiClient = mock(GeminiApiClient.class);
        GeminiUsageMapper usageMapper = mock(GeminiUsageMapper.class);
        LlmUsageService usageService = mock(LlmUsageService.class);
        LlmProperties properties = llmProperties();
        PromptSanitizer sanitizer = mock(PromptSanitizer.class);
        LlmAuditService auditService = mock(LlmAuditService.class);

        GeminiLlmClient client = new GeminiLlmClient(
                apiClient,
                usageMapper,
                usageService,
                properties,
                sanitizer,
                auditService
        );

        LlmRequest request = request("hello world");
        PromptSanitizationResult sanitizationResult = new PromptSanitizationResult(
                11,
                "hello world",
                Set.of(),
                SanitizationAction.ALLOW,
                false
        );
        when(sanitizer.sanitize(request, "gemini", "gemini-2.5-flash")).thenReturn(sanitizationResult);
        when(apiClient.generateContent("gemini-2.5-flash", "hello world"))
                .thenThrow(new IllegalStateException("provider unavailable"));

        assertThatThrownBy(() -> client.generate(request))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("provider unavailable");

        verify(auditService).captureProviderFailure(eq(request), eq("gemini"), eq("gemini-2.5-flash"), eq(sanitizationResult), any(Throwable.class));
        verify(usageService, never()).capture(any(), any());
    }

    private LlmRequest request(String prompt) {
        return new LlmRequest(
                "tenant-1",
                "session-1",
                "request-1",
                "intent_detection",
                null,
                prompt,
                Map.of("endpoint", "/ai/intent")
        );
    }

    private LlmProperties llmProperties() {
        LlmProperties properties = new LlmProperties();
        properties.setApiKey("unused");
        properties.setModel("gemini-2.5-flash");
        properties.setMaxTokens(256);
        properties.setTemperature(0.2);
        return properties;
    }

    private TokenUsage sampleUsage() {
        return TokenUsage.of(
                "gemini",
                "gemini-2.5-flash",
                10,
                20,
                30,
                0,
                0,
                0,
                new BigDecimal("0.00010000"),
                Instant.parse("2026-03-09T12:00:00Z")
        );
    }
}
