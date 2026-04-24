package com.vnova.core.decision.intent.event;

import java.time.Instant;
import java.util.Objects;

import com.vnova.contracts.decision.intent.SupportedIntent;

/**
 * Emitted when Core successfully interprets (validates + normalizes) an AI-provided intent payload.
 *
 * <p>This event is for observability/auditing only and must never drive execution.</p>
 */
public final class IntentInterpretedEvent extends BaseIntentEvent {

    private static final String EVENT_TYPE = "INTENT_INTERPRETED";

    private final SupportedIntent intent;
    private final double confidence;
    private final Instant interpretedAt;

    public IntentInterpretedEvent(
            String correlationId,
            String tenantId,
            String sessionId,
            SupportedIntent intent,
            double confidence,
            Instant interpretedAt,
            com.vnova.observability.event.EventIdGenerator idGenerator,
            com.vnova.observability.event.EventTimeProvider timeProvider) {
        super(correlationId, tenantId, sessionId, idGenerator, timeProvider);
        this.intent = Objects.requireNonNull(intent, "intent must not be null");
        this.interpretedAt = Objects.requireNonNull(interpretedAt, "interpretedAt must not be null");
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

    public Instant getInterpretedAt() {
        return interpretedAt;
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

