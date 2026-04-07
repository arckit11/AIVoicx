package com.vnova.core.logging;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import reactor.core.publisher.Mono;

class AuditEventServiceTest {

    @Test
    void recordActionEventRedactsPayloadAndStoresImmutableMetadata() {
        AuditEventRepository repository = mock(AuditEventRepository.class);
        SensitivePayloadRedactor redactor = new SensitivePayloadRedactor();
        AuditEventService service = new AuditEventService(repository, redactor);
        ArgumentCaptor<AuditEvent> eventCaptor = ArgumentCaptor.forClass(AuditEvent.class);

        when(repository.save(eventCaptor.capture())).thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));

        service.recordActionEventReactive(
                "exec-9",
                "session-9",
                "agent-9",
                "PAYMENT_STEP",
                "FAILED",
                "Bearer abc123",
                "4111-1111-1111-1111",
                "error=downstream timeout")
                .block();

        AuditEvent saved = eventCaptor.getValue();
        assertEquals("exec-9", saved.getExecutionId());
        assertEquals("session-9", saved.getSessionId());
        assertNull(saved.getTenantId());
        assertEquals("agent-9", saved.getAgentId());
        assertEquals("ACTION", saved.getEventCategory());
        assertEquals("EXECUTION_STEP_RECORDED", saved.getEventType());
        assertEquals("PAYMENT_STEP", saved.getStepName());
        assertEquals("FAILED", saved.getStatus());
        assertEquals("[REDACTED]", saved.getInputPayload());
        assertEquals("[REDACTED]", saved.getOutputPayload());
        assertEquals("error=downstream timeout", saved.getMetadata());
    }

    @Test
    void recordDecisionEventAssignsPlatformAgentId() {
        AuditEventRepository repository = mock(AuditEventRepository.class);
        SensitivePayloadRedactor redactor = new SensitivePayloadRedactor();
        AuditEventService service = new AuditEventService(repository, redactor);
        ArgumentCaptor<AuditEvent> eventCaptor = ArgumentCaptor.forClass(AuditEvent.class);

        when(repository.save(eventCaptor.capture())).thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));

        service.recordDecisionEvent(
                "tenant-2",
                "session-2",
                "INTENT_INTERPRETED",
                "RECORDED",
                "input",
                "output",
                "metadata");

        AuditEvent saved = eventCaptor.getValue();
        assertEquals("session-2", saved.getSessionId());
        assertEquals("tenant-2", saved.getTenantId());
        assertEquals("core-decision-engine", saved.getAgentId());
        assertEquals("DECISION", saved.getEventCategory());
    }

    @Test
    void recordDecisionEventUsesProvidedAgentIdWhenAvailable() {
        AuditEventRepository repository = mock(AuditEventRepository.class);
        SensitivePayloadRedactor redactor = new SensitivePayloadRedactor();
        AuditEventService service = new AuditEventService(repository, redactor);
        ArgumentCaptor<AuditEvent> eventCaptor = ArgumentCaptor.forClass(AuditEvent.class);

        when(repository.save(eventCaptor.capture())).thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));

        service.recordDecisionEvent(
                "exec-11",
                "tenant-11",
                "session-11",
                "decision-agent-11",
                "FALLBACK_TRIGGERED",
                "RECORDED",
                "input",
                "output",
                "metadata");

        AuditEvent saved = eventCaptor.getValue();
        assertEquals("exec-11", saved.getExecutionId());
        assertEquals("session-11", saved.getSessionId());
        assertEquals("tenant-11", saved.getTenantId());
        assertEquals("decision-agent-11", saved.getAgentId());
        assertEquals("DECISION", saved.getEventCategory());
        assertEquals("FALLBACK_TRIGGERED", saved.getEventType());
    }

    @Test
    void recordActionEventFallsBackToPlatformAgentIdWhenMissing() {
        AuditEventRepository repository = mock(AuditEventRepository.class);
        SensitivePayloadRedactor redactor = new SensitivePayloadRedactor();
        AuditEventService service = new AuditEventService(repository, redactor);
        ArgumentCaptor<AuditEvent> eventCaptor = ArgumentCaptor.forClass(AuditEvent.class);

        when(repository.save(eventCaptor.capture())).thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));

        service.recordActionEventReactive(
                "exec-10",
                "session-10",
                null,
                "STEP_A",
                "SUCCESS",
                "{}",
                "{}",
                "metadata")
                .block();

        AuditEvent saved = eventCaptor.getValue();
        assertEquals("session-10", saved.getSessionId());
        assertEquals("platform-executor", saved.getAgentId());
        assertEquals("ACTION", saved.getEventCategory());
    }
}
