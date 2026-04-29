package com.vnova.ai.llm.provider.gemini;

import com.vnova.ai.config.LlmProperties;
import com.vnova.ai.llm.api.LlmRequest;
import com.vnova.ai.llm.api.LlmResponse;
import com.vnova.ai.llm.audit.LlmAuditService;
import com.vnova.ai.llm.context.CorrelationContextManager;
import com.vnova.ai.llm.context.CorrelationScope;
import com.vnova.ai.llm.observability.events.LlmTraceEmitter;
import com.vnova.ai.llm.observability.events.LlmTraceStage;
import com.vnova.ai.llm.observability.logging.LlmLogMetadata;
import com.vnova.ai.llm.observability.logging.LlmLogMetadataMapper;
import com.vnova.ai.llm.observability.logging.LlmSafeLogger;
import com.vnova.ai.llm.security.sanitization.PromptBlockedException;
import com.vnova.ai.llm.security.sanitization.PromptSanitizationResult;
import com.vnova.ai.llm.security.sanitization.PromptSanitizer;
import com.vnova.ai.llm.security.sanitization.SanitizationAction;
import com.vnova.ai.llm.usage.LlmUsageService;
import com.vnova.ai.llm.usage.TokenUsage;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GeminiLlmClientSecurityAuditTest {

        @Test
        void blockedPrompt_doesNotCallProvider() {
                TestFixture fixture = fixture();

                GeminiLlmClient client = fixture.client();

                LlmRequest request = request("Authorization: Bearer super-secret");
                when(fixture.sanitizer.sanitize(request, "gemini", "gemini-2.5-flash"))
                                .thenReturn(new PromptSanitizationResult(
                                                request.prompt().length(),
                                                "[REDACTED]",
                                                Set.of("bearer_token"),
                                                SanitizationAction.BLOCK,
                                                true));

                assertThatThrownBy(() -> client.generate(request))
                                .isInstanceOf(PromptBlockedException.class)
                                .hasMessageContaining("blocked");

                verify(fixture.apiClient, never()).generateContent(any(), any());
                verify(fixture.usageService, never()).capture(any(), any());
                verify(fixture.auditService).captureRequestBlockedReactive(eq(request), eq("gemini"), eq("gemini-2.5-flash"),
                                any());

                ArgumentCaptor<LlmTraceStage> stageCaptor = ArgumentCaptor.forClass(LlmTraceStage.class);
                verify(fixture.traceEmitter, times(4)).emit(
                                stageCaptor.capture(),
                                any(),
                                eq("corr-1"),
                                eq(request),
                                eq("gemini"),
                                eq("gemini-2.5-flash"),
                                any(),
                                any(),
                                any(),
                                any(),
                                anyBoolean());
                assertThat(stageCaptor.getAllValues()).containsExactly(
                                LlmTraceStage.LLM_REQUEST_RECEIVED,
                                LlmTraceStage.LLM_PROMPT_SANITIZED,
                                LlmTraceStage.LLM_REQUEST_BLOCKED,
                                LlmTraceStage.LLM_FLOW_COMPLETED);
                verify(fixture.scope).close();
        }

        @Test
        void normalPrompt_keepsExistingFlowAndCapturesObservability() {
                TestFixture fixture = fixture();

                GeminiLlmClient client = fixture.client();

                LlmRequest request = request("hello world");
                PromptSanitizationResult sanitizationResult = new PromptSanitizationResult(
                                11,
                                "hello world",
                                Set.of(),
                                SanitizationAction.ALLOW,
                                false);
                when(fixture.sanitizer.sanitize(request, "gemini", "gemini-2.5-flash")).thenReturn(sanitizationResult);

                GeminiDtos.GeminiGenerateResponse raw = new GeminiDtos.GeminiGenerateResponse();
                raw.responseId = "resp-1";
                GeminiDtos.Candidate candidate = new GeminiDtos.Candidate();
                candidate.content = new GeminiDtos.Content();
                GeminiDtos.Part part = new GeminiDtos.Part();
                part.text = "model-response";
                candidate.content.parts = java.util.List.of(part);
                raw.candidates = java.util.List.of(candidate);

                when(fixture.apiClient.generateContentReactive("gemini-2.5-flash", "hello world", "corr-1"))
                                .thenReturn(Mono.just(raw));
                TokenUsage usage = sampleUsage();
                when(fixture.usageMapper.map("gemini-2.5-flash", raw.usageMetadata)).thenReturn(usage);
                when(fixture.usageService.captureReactive(any(), any())).thenReturn(Mono.empty());

                LlmResponse response = client.generate(request);

                assertThat(response.provider()).isEqualTo("gemini");
                assertThat(response.model()).isEqualTo("gemini-2.5-flash");
                assertThat(response.responseText()).isEqualTo("model-response");
                assertThat(response.actionEnum()).isNull();
                assertThat(response.actionPayload()).isEqualTo(Map.of());
                assertThat(response.tokenUsage()).isEqualTo(usage);
                assertThat(response.rawResponseId()).isEqualTo("resp-1");

                verify(fixture.apiClient).generateContentReactive("gemini-2.5-flash", "hello world", "corr-1");
                verify(fixture.usageService).captureReactive(eq(request), any(LlmResponse.class));
                verify(fixture.auditService).captureRequestReceivedReactive(eq(request), eq("gemini"), eq("gemini-2.5-flash"));
                verify(fixture.auditService).capturePromptSanitizedReactive(eq(request), eq("gemini"), eq("gemini-2.5-flash"),
                                eq(sanitizationResult));
                verify(fixture.auditService).captureProviderCallStartedReactive(eq(request), eq("gemini"),
                                eq("gemini-2.5-flash"), eq(sanitizationResult));
                verify(fixture.auditService).captureProviderResponseReactive(eq(request), eq("gemini"), eq("gemini-2.5-flash"),
                                eq(sanitizationResult), eq("request-1"));
                verify(fixture.auditService, never()).captureProviderFailureReactive(any(), any(), any(), any(), any());
                verify(fixture.logMetadataMapper, atLeastOnce()).map(
                                anyString(),
                                eq(request),
                                eq("corr-1"),
                                eq("gemini"),
                                eq("gemini-2.5-flash"),
                                any(),
                                any(),
                                any(),
                                anyBoolean(),
                                anyString(),
                                any());

                ArgumentCaptor<LlmTraceStage> stageCaptor = ArgumentCaptor.forClass(LlmTraceStage.class);
                verify(fixture.traceEmitter, times(7)).emit(
                                stageCaptor.capture(),
                                any(),
                                eq("corr-1"),
                                eq(request),
                                eq("gemini"),
                                eq("gemini-2.5-flash"),
                                any(),
                                any(),
                                any(),
                                any(),
                                anyBoolean());
                assertThat(stageCaptor.getAllValues()).containsExactly(
                                LlmTraceStage.LLM_REQUEST_RECEIVED,
                                LlmTraceStage.LLM_PROMPT_SANITIZED,
                                LlmTraceStage.LLM_PROVIDER_CALL_STARTED,
                                LlmTraceStage.LLM_PROVIDER_CALL_COMPLETED,
                                LlmTraceStage.LLM_USAGE_RECORDED,
                                LlmTraceStage.LLM_AUDIT_RECORDED,
                                LlmTraceStage.LLM_FLOW_COMPLETED);
                verify(fixture.scope).close();
        }

        @Test
        void providerFailure_isAuditedAndEmitsFailureStages() {
                TestFixture fixture = fixture();

                GeminiLlmClient client = fixture.client();

                LlmRequest request = request("hello world");
                PromptSanitizationResult sanitizationResult = new PromptSanitizationResult(
                                11,
                                "hello world",
                                Set.of(),
                                SanitizationAction.ALLOW,
                                false);
                when(fixture.sanitizer.sanitize(request, "gemini", "gemini-2.5-flash")).thenReturn(sanitizationResult);
                when(fixture.apiClient.generateContentReactive("gemini-2.5-flash", "hello world", "corr-1"))
                                .thenReturn(Mono.error(new IllegalStateException("provider unavailable")));

                assertThatThrownBy(() -> client.generate(request))
                                .isInstanceOf(IllegalStateException.class)
                                .hasMessageContaining("provider unavailable");

                verify(fixture.auditService).captureProviderFailureReactive(eq(request), eq("gemini"), eq("gemini-2.5-flash"),
                                eq(sanitizationResult), any(Throwable.class));
                verify(fixture.usageService, never()).captureReactive(any(), any());

                ArgumentCaptor<LlmTraceStage> stageCaptor = ArgumentCaptor.forClass(LlmTraceStage.class);
                verify(fixture.traceEmitter, times(5)).emit(
                                stageCaptor.capture(),
                                any(),
                                eq("corr-1"),
                                eq(request),
                                eq("gemini"),
                                eq("gemini-2.5-flash"),
                                any(),
                                any(),
                                any(),
                                any(),
                                anyBoolean());
                assertThat(stageCaptor.getAllValues()).containsExactly(
                                LlmTraceStage.LLM_REQUEST_RECEIVED,
                                LlmTraceStage.LLM_PROMPT_SANITIZED,
                                LlmTraceStage.LLM_PROVIDER_CALL_STARTED,
                                LlmTraceStage.LLM_PROVIDER_CALL_FAILED,
                                LlmTraceStage.LLM_FLOW_COMPLETED);
                verify(fixture.scope).close();
        }

        private TestFixture fixture() {
                GeminiApiClient apiClient = mock(GeminiApiClient.class);
                GeminiUsageMapper usageMapper = mock(GeminiUsageMapper.class);
                LlmUsageService usageService = mock(LlmUsageService.class);
                LlmProperties properties = llmProperties();
                PromptSanitizer sanitizer = mock(PromptSanitizer.class);
                LlmAuditService auditService = mock(LlmAuditService.class);
                when(auditService.captureRequestReceivedReactive(any(), anyString(), anyString()))
                                .thenReturn(Mono.empty());
                when(auditService.capturePromptSanitizedReactive(any(), anyString(), anyString(), any()))
                                .thenReturn(Mono.empty());
                when(auditService.captureRequestBlockedReactive(any(), anyString(), anyString(), any()))
                                .thenReturn(Mono.empty());
                when(auditService.captureProviderCallStartedReactive(any(), anyString(), anyString(), any()))
                                .thenReturn(Mono.empty());
                when(auditService.captureProviderResponseReactive(any(), anyString(), anyString(), any(), anyString()))
                                .thenReturn(Mono.empty());
                when(auditService.captureProviderFailureReactive(any(), anyString(), anyString(), any(), any()))
                                .thenReturn(Mono.empty());
                CorrelationContextManager correlationContextManager = mock(CorrelationContextManager.class);
                CorrelationScope scope = mock(CorrelationScope.class);
                when(scope.correlationId()).thenReturn("corr-1");
                when(correlationContextManager.openScope(any(LlmRequest.class))).thenReturn(scope);

                LlmLogMetadataMapper logMetadataMapper = mock(LlmLogMetadataMapper.class);
                when(logMetadataMapper.map(anyString(), any(), anyString(), anyString(), anyString(), any(), any(),
                                any(), anyBoolean(), anyString(), any()))
                                .thenReturn(dummyMetadata());

                LlmSafeLogger safeLogger = mock(LlmSafeLogger.class);
                LlmTraceEmitter traceEmitter = mock(LlmTraceEmitter.class);

                GeminiLlmClient client = new GeminiLlmClient(
                                apiClient,
                                usageMapper,
                                usageService,
                                properties,
                                sanitizer,
                                auditService,
                                correlationContextManager,
                                logMetadataMapper,
                                safeLogger,
                                traceEmitter);

                return new TestFixture(
                                client,
                                apiClient,
                                usageMapper,
                                usageService,
                                sanitizer,
                                auditService,
                                correlationContextManager,
                                scope,
                                logMetadataMapper,
                                traceEmitter);
        }

        private LlmRequest request(String prompt) {
                return new LlmRequest(
                                "tenant-1",
                                "session-1",
                                "request-1",
                                "intent_detection",
                                null,
                                prompt,
                                Map.of("endpoint", "/ai/intent"));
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
                                Instant.parse("2026-03-09T12:00:00Z"));
        }

        private LlmLogMetadata dummyMetadata() {
                return new LlmLogMetadata(
                                "EVENT",
                                "tenant-1",
                                "session-1",
                                "request-1",
                                "corr-1",
                                "gemini",
                                "gemini-2.5-flash",
                                "intent_detection",
                                "/ai/intent",
                                10,
                                10,
                                1L,
                                1,
                                1,
                                2,
                                false,
                                0,
                                "ALLOW",
                                "hash-1",
                                "hash-2",
                                "SUCCESS",
                                null,
                                Instant.parse("2026-03-10T10:00:00Z"));
        }

        private record TestFixture(
                        GeminiLlmClient client,
                        GeminiApiClient apiClient,
                        GeminiUsageMapper usageMapper,
                        LlmUsageService usageService,
                        PromptSanitizer sanitizer,
                        LlmAuditService auditService,
                        CorrelationContextManager correlationContextManager,
                        CorrelationScope scope,
                        LlmLogMetadataMapper logMetadataMapper,
                        LlmTraceEmitter traceEmitter) {
        }
}
