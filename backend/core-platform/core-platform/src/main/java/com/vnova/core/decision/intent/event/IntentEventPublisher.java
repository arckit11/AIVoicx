package com.vnova.core.decision.intent.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.vnova.core.decision.intent.ambiguity.AmbiguityEvaluation;
import com.vnova.core.decision.intent.ambiguity.AmbiguityReason;
import com.vnova.core.events.EventPublisher;
import com.vnova.core.decision.intent.NormalizedIntent;
import com.vnova.core.logging.AuditEventService;
import com.vnova.observability.logging.LogConstants;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;

import java.time.Instant;
import java.util.Set;

/**
 * Publishes decision-layer intent events for observability and auditing.
 *
 * <p>Publishing is best-effort and must not affect routing decisions.</p>
 */
@Component
public class IntentEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(IntentEventPublisher.class);
    private static final String INTERPRETED_METRIC = "vnova_intent_interpreted_total";
    private static final String AMBIGUOUS_METRIC = "vnova_intent_ambiguous_total";
    private static final String ROUTING_DECISION_METRIC = "vnova_intent_routing_decisions_total";
    private static final String EVENT_PUBLISH_FAILURE_METRIC = "vnova_intent_event_publish_failures_total";

    private final EventPublisher eventPublisher;
    private final MeterRegistry meterRegistry;
    private final AuditEventService auditEventService;

    @Autowired
    public IntentEventPublisher(EventPublisher eventPublisher, MeterRegistry meterRegistry) {
        this(eventPublisher, meterRegistry, null);
    }

<<<<<<< HEAD
    @org.springframework.beans.factory.annotation.Autowired
=======
    @Autowired
>>>>>>> 77c99e444cde58a59a2e89cba274d3f421f4dad7
    public IntentEventPublisher(
            EventPublisher eventPublisher,
            MeterRegistry meterRegistry,
            @org.springframework.lang.Nullable AuditEventService auditEventService) {
        this.eventPublisher = eventPublisher;
        this.meterRegistry = meterRegistry;
        this.auditEventService = auditEventService;
    }

    public void publishInterpreted(NormalizedIntent intent) {
        if (intent == null) {
            return;
        }
        publishInterpreted(resolveTenantFromContext(), resolveSessionFromContext(), intent);
    }

    public void publishInterpreted(String tenantId, String sessionId, NormalizedIntent intent) {
        if (intent == null || tenantId == null || tenantId.isBlank() || sessionId == null || sessionId.isBlank()) {
            log.warn("Skipping intent interpreted publish due to invalid event arguments");
            return;
        }

        IntentInterpretedEvent event;
        try {
            event = new IntentInterpretedEvent(
                    tenantId,
                    sessionId,
                    intent.action(),
                    intent.confidence(),
                    intent.interpretedAt());
        } catch (RuntimeException ex) {
            log.warn("Skipping invalid intent interpreted event for session {}", sessionId, ex);
            return;
        }

        try {
            eventPublisher.publish(event);
        } catch (RuntimeException publishError) {
            Counter.builder(EVENT_PUBLISH_FAILURE_METRIC)
                    .description("Total intent event publish failures")
                    .tag("event", event.getEventType())
                    .register(meterRegistry)
                    .increment();
            log.error("Failed to publish intent interpreted event for session {}", sessionId, publishError);
            // Best-effort: do not affect routing.
        }

        recordDecisionAudit(
                tenantId,
                sessionId,
                event.getEventType(),
                "RECORDED",
                "action=" + intent.action().name(),
                "action=" + intent.action().name() + ", confidence=" + intent.confidence(),
                "interpretedAt=" + intent.interpretedAt());

        log.debug("[INTENT] interpreted | tenantId={} | sessionId={} | action={} | confidence={} | interpretedAt={}",
                tenantId, sessionId, intent.action().name(), intent.confidence(), intent.interpretedAt());

        Counter.builder(INTERPRETED_METRIC)
                .description("Total interpreted intents by type")
                .tag("action", intent.action().name())
                .register(meterRegistry)
                .increment();
    }

    public void publishAmbiguousDetected(NormalizedIntent intent, AmbiguityEvaluation evaluation, Instant detectedAt) {
        if (intent == null || evaluation == null) {
            return;
        }
        publishAmbiguousDetected(resolveTenantFromContext(), resolveSessionFromContext(), intent, evaluation, detectedAt);
    }

    public void publishAmbiguousDetected(
            String tenantId,
            String sessionId,
            NormalizedIntent intent,
            AmbiguityEvaluation evaluation,
            Instant detectedAt) {
        if (intent == null
                || evaluation == null
                || tenantId == null || tenantId.isBlank()
                || sessionId == null || sessionId.isBlank()) {
            log.warn("Skipping ambiguous intent publish due to invalid event arguments");
            return;
        }

        AmbiguityReason primary = primaryReason(evaluation.reasons());
        Instant at = detectedAt != null ? detectedAt : intent.interpretedAt();

        AmbiguousIntentDetectedEvent event;
        try {
            event = new AmbiguousIntentDetectedEvent(
                    tenantId,
                    sessionId,
                    intent.action(),
                    intent.confidence(),
                    primary,
                    evaluation.reasons(),
                    at);
        } catch (RuntimeException ex) {
            log.warn("Skipping invalid ambiguous intent event for session {}", sessionId, ex);
            return;
        }

        try {
            eventPublisher.publish(event);
        } catch (RuntimeException publishError) {
            Counter.builder(EVENT_PUBLISH_FAILURE_METRIC)
                    .description("Total intent event publish failures")
                    .tag("event", event.getEventType())
                    .register(meterRegistry)
                    .increment();
            log.error("Failed to publish ambiguous intent event for session {}", sessionId, publishError);
            // Best-effort: do not affect routing.
        }

        recordDecisionAudit(
                tenantId,
                sessionId,
                event.getEventType(),
                "RECORDED",
                "action=" + intent.action().name(),
                "action=" + intent.action().name()
                        + ", confidence=" + intent.confidence()
                        + ", primaryReason=" + event.getAmbiguityReason().name(),
                "detectedAt=" + at + ", reasons=" + event.getReasons());

        log.debug("[INTENT] ambiguous | tenantId={} | sessionId={} | action={} | confidence={} | reason={} | detectedAt={}",
                tenantId, sessionId, intent.action().name(), intent.confidence(), event.getAmbiguityReason().name(), at);

        Counter.builder(AMBIGUOUS_METRIC)
                .description("Total ambiguous intents by primary reason")
                .tag("reason", event.getAmbiguityReason().name())
                .tag("action", intent.action().name())
                .register(meterRegistry)
                .increment();
    }

    private static AmbiguityReason primaryReason(Set<AmbiguityReason> reasons) {
        if (reasons == null || reasons.isEmpty()) {
            return AmbiguityReason.LOW_CONFIDENCE;
        }
        if (reasons.contains(AmbiguityReason.UNSUPPORTED_INTENT)) {
            return AmbiguityReason.UNSUPPORTED_INTENT;
        }
        if (reasons.contains(AmbiguityReason.LOW_CONFIDENCE)) {
            return AmbiguityReason.LOW_CONFIDENCE;
        }
        if (reasons.contains(AmbiguityReason.MISSING_REQUIRED_ENTITIES)) {
            return AmbiguityReason.MISSING_REQUIRED_ENTITIES;
        }
        if (reasons.contains(AmbiguityReason.INVALID_REQUIRED_ENTITY_VALUE)) {
            return AmbiguityReason.INVALID_REQUIRED_ENTITY_VALUE;
        }
        return reasons.iterator().next();
    }

    public void publishRoutingDecision(NormalizedIntent intent, RoutingDecisionOutcome outcome, Instant decidedAt) {
        if (intent == null || outcome == null) {
            return;
        }
        publishRoutingDecision(resolveTenantFromContext(), resolveSessionFromContext(), intent, outcome, decidedAt);
    }

    public void publishRoutingDecision(
            String tenantId,
            String sessionId,
            NormalizedIntent intent,
            RoutingDecisionOutcome outcome,
            Instant decidedAt) {
        if (intent == null
                || outcome == null
                || tenantId == null || tenantId.isBlank()
                || sessionId == null || sessionId.isBlank()) {
            log.warn("Skipping intent routing decision publish due to invalid event arguments");
            return;
        }

        Instant at = decidedAt != null ? decidedAt : intent.interpretedAt();

        IntentRoutingDecisionEvent event;
        try {
            event = new IntentRoutingDecisionEvent(
                    tenantId,
                    sessionId,
                    intent.action(),
                    intent.confidence(),
                    outcome,
                    at);
        } catch (RuntimeException ex) {
            log.warn("Skipping invalid intent routing decision event for session {}", sessionId, ex);
            return;
        }

        try {
            eventPublisher.publish(event);
        } catch (RuntimeException publishError) {
            Counter.builder(EVENT_PUBLISH_FAILURE_METRIC)
                    .description("Total intent event publish failures")
                    .tag("event", event.getEventType())
                    .register(meterRegistry)
                    .increment();
            log.error("Failed to publish intent routing decision event for session {}", sessionId, publishError);
            // Best-effort: do not affect routing.
        }

        recordDecisionAudit(
                tenantId,
                sessionId,
                event.getEventType(),
                "RECORDED",
                "action=" + intent.action().name(),
                "action=" + intent.action().name()
                        + ", confidence=" + intent.confidence()
                        + ", outcome=" + outcome.name(),
                "decidedAt=" + at);

        log.debug("[INTENT] routing-decision | tenantId={} | sessionId={} | action={} | confidence={} | outcome={} | decidedAt={}",
                tenantId, sessionId, intent.action().name(), intent.confidence(), outcome.name(), at);

        Counter.builder(ROUTING_DECISION_METRIC)
                .description("Total routing decisions by intent and outcome")
                .tag("action", intent.action().name())
                .tag("outcome", outcome.name())
                .register(meterRegistry)
                .increment();
    }

    private String resolveTenantFromContext() {
        return MDC.get(LogConstants.TENANT_ID);
    }

    private String resolveSessionFromContext() {
        return MDC.get(LogConstants.SESSION_ID);
    }

    private void recordDecisionAudit(
            String tenantId,
            String sessionId,
            String eventType,
            String status,
            String inputPayload,
            String outputPayload,
            String metadata) {
        if (auditEventService == null) {
            return;
        }
        auditEventService.recordDecisionEvent(
                tenantId,
                sessionId,
                eventType,
                status,
                inputPayload,
                outputPayload,
                metadata);
    }
}
