package com.vnova.core.decision.intent.event;

import java.time.Instant;
import java.util.Objects;

import com.vnova.contracts.decision.intent.SupportedIntent;

/**
 * Emitted when the Decision Engine makes a deterministic routing decision for an intent.
 *
 * <p>This event is for observability/auditing only and must never drive execution.</p>
 */
public final class IntentRoutingDecisionEvent extends BaseIntentEvent {

    private static final String EVENT_TYPE = "INTENT_ROUTING_DECISION";

    private final SupportedIntent intent;
    private final double confidence;
    private final RoutingDecisionOutcome outcome;
    private final Instant decidedAt;

    public IntentRoutingDecisionEvent(
            String correlationId,
            String tenantId,
            String sessionId,
            SupportedIntent intent,
            double confidence,
            RoutingDecisionOutcome outcome,
            Instant decidedAt,
            com.vnova.observability.event.EventIdGenerator idGenerator,
            com.vnova.observability.event.EventTimeProvider timeProvider) {
        super(correlationId, tenantId, sessionId, idGenerator, timeProvider);
        this.intent = Objects.requireNonNull(intent, "intent must not be null");
        this.outcome = Objects.requireNonNull(outcome, "outcome must not be null");
        this.decidedAt = Objects.requireNonNull(decidedAt, "decidedAt must not be null");
        this.confidence = normalizeConfidence(confidence);
    }

    @Override
    public String getEventType() {
        return EVENT_TYPE;
    }

    public SupportedIntent getIntent() {
        return intent;
    }

    public double getConfidence() {
        return confidence;
    }

    public RoutingDecisionOutcome getOutcome() {
        return outcome;
    }

    public Instant getDecidedAt() {
        return decidedAt;
    }

    private static double normalizeConfidence(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            return 0.0;
        }
        if (value <= 0.0) {
            return 0.0;
        }
        if (value >= 1.0) {
            return 1.0;
        }
        return value;
    }
}

