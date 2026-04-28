package com.vnova.ai.llm.audit;

import com.vnova.ai.llm.api.LlmRequest;
import com.vnova.ai.llm.security.sanitization.PromptSanitizationResult;
import com.vnova.ai.llm.security.sanitization.SanitizationAction;
import com.vnova.ai.llm.support.RequestContext;
import com.vnova.ai.llm.support.RequestContextHolder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SuppressWarnings("null")
class LlmAuditServiceTest {

    @AfterEach
    void cleanup() {
        RequestContextHolder.clear();
    }

    @Test
    void captureProviderResponse_persistsSuccessAuditRecord() {
        LlmAuditRepository repository = mock(LlmAuditRepository.class);
        LlmAuditEventPublisher publisher = mock(LlmAuditEventPublisher.class);
        when(repository.save(any(LlmAuditRecord.class))).thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));

        LlmAuditService service = new LlmAuditService(
                repository,
                publisher,
                new AuditPayloadHasher(),
                Clock.fixed(Instant.parse("2026-03-09T12:00:00Z"), ZoneOffset.UTC)
        );

        LlmRequest request = request("safe prompt");
        PromptSanitizationResult sanitization = new PromptSanitizationResult(
                11,
                "safe prompt",
                Set.of(),
                SanitizationAction.ALLOW,
                false
        );

        RequestContextHolder.set(new RequestContext(
                "tenant-1",
                "session-1",
                "request-1",
                "/ai/intent",
                "intent_detection",
                "corr-1"
        ));

        service.captureProviderResponse(request, "gemini", "gemini-2.5-flash", sanitization, "request-1");

        org.mockito.ArgumentCaptor<LlmAuditRecord> captor = org.mockito.ArgumentCaptor.forClass(LlmAuditRecord.class);
        verify(repository).save(captor.capture());

        LlmAuditRecord record = captor.getValue();
        assertThat(record.getStatus()).isEqualTo(LlmAuditStatus.PROVIDER_RESPONSE_RECEIVED);
        assertThat(record.isBlocked()).isFalse();
        assertThat(record.getSanitizedPrompt()).isEqualTo("safe prompt");
        assertThat(record.getPromptHash()).isNotBlank();
        assertThat(record.getTokenUsageReference()).isEqualTo("request-1");
        assertThat(record.getCorrelationId()).isEqualTo("corr-1");

        org.mockito.ArgumentCaptor<LlmAuditEvent> eventCaptor = org.mockito.ArgumentCaptor.forClass(LlmAuditEvent.class);
        verify(publisher).publish(eventCaptor.capture());
        LlmAuditEvent event = eventCaptor.getValue();
        assertThat(event.status()).isEqualTo("PROVIDER_RESPONSE_RECEIVED");
        assertThat(event.correlationId()).isEqualTo("corr-1");
        assertThat(event.toString()).doesNotContain("safe prompt");
    }

    @Test
    void captureRequestBlocked_doesNotStorePromptBody() {
        LlmAuditRepository repository = mock(LlmAuditRepository.class);
        LlmAuditEventPublisher publisher = mock(LlmAuditEventPublisher.class);
        when(repository.save(any(LlmAuditRecord.class))).thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));

        LlmAuditService service = new LlmAuditService(
                repository,
                publisher,
                new AuditPayloadHasher(),
                Clock.fixed(Instant.parse("2026-03-09T12:00:00Z"), ZoneOffset.UTC)
        );

        LlmRequest request = request("Bearer secret-token");
        PromptSanitizationResult sanitization = new PromptSanitizationResult(
                19,
                "[REDACTED]",
                Set.of("bearer_token"),
                SanitizationAction.BLOCK,
                true
        );

        service.captureRequestBlocked(request, "gemini", "gemini-2.5-flash", sanitization);

        org.mockito.ArgumentCaptor<LlmAuditRecord> captor = org.mockito.ArgumentCaptor.forClass(LlmAuditRecord.class);
        verify(repository).save(captor.capture());

        LlmAuditRecord record = captor.getValue();
        assertThat(record.getStatus()).isEqualTo(LlmAuditStatus.REQUEST_BLOCKED);
        assertThat(record.isBlocked()).isTrue();
        assertThat(record.getSanitizedPrompt()).isNull();
        assertThat(record.getPromptHash()).isNotBlank();
        assertThat(record.getSanitizationRules()).contains("bearer_token");

        org.mockito.ArgumentCaptor<LlmAuditEvent> eventCaptor = org.mockito.ArgumentCaptor.forClass(LlmAuditEvent.class);
        verify(publisher).publish(eventCaptor.capture());
        LlmAuditEvent event = eventCaptor.getValue();
        assertThat(event.status()).isEqualTo("REQUEST_BLOCKED");
        assertThat(event.toString()).doesNotContain("secret-token");
    }

    @Test
    void captureProviderFailure_redactsSecretsFromErrorMessage() {
        LlmAuditRepository repository = mock(LlmAuditRepository.class);
        LlmAuditEventPublisher publisher = mock(LlmAuditEventPublisher.class);
        when(repository.save(any(LlmAuditRecord.class))).thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));

        LlmAuditService service = new LlmAuditService(
                repository,
                publisher,
                new AuditPayloadHasher(),
                Clock.fixed(Instant.parse("2026-03-09T12:00:00Z"), ZoneOffset.UTC)
        );

        LlmRequest request = request("safe prompt");
        PromptSanitizationResult sanitization = new PromptSanitizationResult(
                11,
                "safe prompt",
                Set.of(),
                SanitizationAction.ALLOW,
                false
        );

        Throwable error = new IllegalStateException("Auth failed Bearer supersecret api_key=abcd123456");
        service.captureProviderFailure(request, "gemini", "gemini-2.5-flash", sanitization, error);

        org.mockito.ArgumentCaptor<LlmAuditRecord> captor = org.mockito.ArgumentCaptor.forClass(LlmAuditRecord.class);
        verify(repository).save(captor.capture());

        LlmAuditRecord record = captor.getValue();
        assertThat(record.getStatus()).isEqualTo(LlmAuditStatus.PROVIDER_FAILURE);
        assertThat(record.getErrorMessage()).doesNotContain("supersecret");
        assertThat(record.getErrorMessage()).doesNotContain("abcd123456");
        assertThat(record.getErrorMessage()).contains("[REDACTED]");
        assertThat(record.getCorrelationId()).isEqualTo("request-1");
    }

    @Test
    void repositoryFailure_doesNotBreakMainFlow() {
        LlmAuditRepository repository = mock(LlmAuditRepository.class);
        when(repository.save(any(LlmAuditRecord.class))).thenReturn(Mono.error(new IllegalStateException("db down")));

        LlmAuditService service = new LlmAuditService(
                repository,
                mock(LlmAuditEventPublisher.class),
                new AuditPayloadHasher(),
                Clock.systemUTC()
        );

        LlmRequest request = request("safe prompt");

        assertThatCode(() -> service.captureRequestReceived(request, "gemini", "gemini-2.5-flash"))
                .doesNotThrowAnyException();
    }

    @Test
    void queryMethodsAvailableForTenantSessionRequestAndModel() {
        LlmAuditRepository repository = mock(LlmAuditRepository.class);

        Instant from = Instant.parse("2026-03-09T00:00:00Z");
        Instant to = Instant.parse("2026-03-09T23:59:59Z");

        repository.findByRequestIdOrderByEventTimestampAsc("request-1");
        repository.findByCorrelationIdOrderByEventTimestampAsc("corr-1");
        repository.findBySessionIdOrderByEventTimestampAsc("session-1");
        repository.findByTenantIdAndEventTimestampBetweenOrderByEventTimestampAsc("tenant-1", from, to);
        repository.findByTenantIdAndProviderAndModelAndEventTimestampBetweenOrderByEventTimestampAsc(
                "tenant-1", "gemini", "gemini-2.5-flash", from, to);

        verify(repository).findByRequestIdOrderByEventTimestampAsc("request-1");
        verify(repository).findByCorrelationIdOrderByEventTimestampAsc("corr-1");
        verify(repository).findBySessionIdOrderByEventTimestampAsc("session-1");
        verify(repository).findByTenantIdAndEventTimestampBetweenOrderByEventTimestampAsc("tenant-1", from, to);
        verify(repository).findByTenantIdAndProviderAndModelAndEventTimestampBetweenOrderByEventTimestampAsc(
                "tenant-1", "gemini", "gemini-2.5-flash", from, to);
        verify(repository, never()).save(any(LlmAuditRecord.class));
    }

    private LlmRequest request(String prompt) {
        return new LlmRequest(
                "tenant-1",
                "session-1",
                "request-1",
                "intent_detection",
                "gemini-2.5-flash",
                prompt,
                Map.of("endpoint", "/ai/intent")
        );
    }
}
