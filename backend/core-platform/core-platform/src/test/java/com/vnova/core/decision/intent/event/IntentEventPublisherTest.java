package com.vnova.core.decision.intent.event;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import java.time.Instant;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.vnova.contracts.decision.intent.SupportedIntent;
import com.vnova.core.decision.intent.NormalizedIntent;
import com.vnova.core.decision.intent.ambiguity.AmbiguityEvaluation;
import com.vnova.core.decision.intent.ambiguity.AmbiguityReason;
import com.vnova.core.events.EventPublisher;
import com.vnova.core.logging.AuditEventService;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

class IntentEventPublisherTest {

    @Test
    void publishInterpretedRecordsImmutableAuditEvent() {
        EventPublisher eventPublisher = mock(EventPublisher.class);
        AuditEventService auditEventService = mock(AuditEventService.class);
        IntentEventPublisher publisher = new IntentEventPublisher(
                eventPublisher,
                new SimpleMeterRegistry(),
                auditEventService);

        NormalizedIntent intent = new NormalizedIntent(
                SupportedIntent.ADD_TO_CART,
                0.91,
                Instant.parse("2026-04-01T10:15:30Z"),
                Map.of("sku", "sku-1"));

        publisher.publishInterpreted("tenant-1", "session-1", intent);

        verify(auditEventService).recordDecisionEvent(
                eq("tenant-1"),
                eq("session-1"),
                eq("INTENT_INTERPRETED"),
                eq("RECORDED"),
                eq("action=ADD_TO_CART"),
                eq("action=ADD_TO_CART, confidence=0.91"),
                eq("interpretedAt=2026-04-01T10:15:30Z"));
    }

    @Test
    void publishAmbiguousAndRoutingDecisionRecordImmutableAuditEvents() {
        EventPublisher eventPublisher = mock(EventPublisher.class);
        AuditEventService auditEventService = mock(AuditEventService.class);
        IntentEventPublisher publisher = new IntentEventPublisher(
                eventPublisher,
                new SimpleMeterRegistry(),
                auditEventService);

        NormalizedIntent intent = new NormalizedIntent(
                SupportedIntent.CHECKOUT,
                0.42,
                Instant.parse("2026-04-01T10:15:30Z"),
                Map.of());
        Instant detectedAt = Instant.parse("2026-04-01T10:16:00Z");
        Instant decidedAt = Instant.parse("2026-04-01T10:16:30Z");

        publisher.publishAmbiguousDetected(
                "tenant-2",
                "session-2",
                intent,
                new AmbiguityEvaluation(
                        SupportedIntent.CHECKOUT,
                        true,
                        Set.of(AmbiguityReason.LOW_CONFIDENCE),
                        Set.of("paymentMethod")),
                detectedAt);

        publisher.publishRoutingDecision(
                "tenant-2",
                "session-2",
                intent,
                RoutingDecisionOutcome.ROUTED,
                decidedAt);

        verify(auditEventService).recordDecisionEvent(
                eq("tenant-2"),
                eq("session-2"),
                eq("AMBIGUOUS_INTENT_DETECTED"),
                eq("RECORDED"),
                eq("action=CHECKOUT"),
                eq("action=CHECKOUT, confidence=0.42, primaryReason=LOW_CONFIDENCE"),
                eq("detectedAt=2026-04-01T10:16:00Z, reasons=[LOW_CONFIDENCE]"));

        verify(auditEventService).recordDecisionEvent(
                eq("tenant-2"),
                eq("session-2"),
                eq("INTENT_ROUTING_DECISION"),
                eq("RECORDED"),
                eq("action=CHECKOUT"),
                eq("action=CHECKOUT, confidence=0.42, outcome=ROUTED"),
                eq("decidedAt=2026-04-01T10:16:30Z"));
    }
}
