package com.vnova.core.decision.intent.event;

import java.time.Instant;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

import com.vnova.contracts.decision.intent.SupportedIntent;
import com.vnova.core.decision.intent.ambiguity.AmbiguityReason;

/**
 * Emitted when Core flags a normalized intent as ambiguous.
 *
 * <p>This event is for observability/auditing only and must never drive execution.</p>
 */
public final class AmbiguousIntentDetectedEvent extends BaseIntentEvent {

    private static final String EVENT_TYPE = "AMBIGUOUS_INTENT_DETECTED";

    private final SupportedIntent intent;
    private final double confidence;
    private final AmbiguityReason ambiguityReason;
    private final Set<AmbiguityReason> reasons;
    private final Instant ambiguityDetectedAt;

    public AmbiguousIntentDetectedEvent(
            String correlationId,
            String tenantId,
            String sessionId,
            SupportedIntent intent,
            double confidence,
            AmbiguityReason ambiguityReason,
            Set<AmbiguityReason> reasons,
            Instant ambiguityDetectedAt,
            com.vnova.observability.event.EventIdGenerator idGenerator,
            com.vnova.observability.event.EventTimeProvider timeProvider) {
        super(correlationId, tenantId, sessionId, idGenerator, timeProvider);
        this.intent = Objects.requireNonNull(intent, "intent must not be null");
        this.ambiguityReason = Objects.requireNonNull(ambiguityReason, "ambiguityReason must not be null");
        this.ambiguityDetectedAt = Objects.requireNonNull(ambiguityDetectedAt, "ambiguityDetectedAt must not be null");
        this.confidence = normalizeConfidence(confidence);
        this.reasons = reasons == null ? EnumSet.of(ambiguityReason) : EnumSet.copyOf(reasons);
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

    /**
     * Primary, deterministic ambiguity reason for low-cardinality observability.
     */
    public AmbiguityReason getAmbiguityReason() {
        return ambiguityReason;
    }

    /**
     * Full set of deterministic ambiguity reasons (may include multiple).
     */
    public Set<AmbiguityReason> getReasons() {
        return reasons;
    }

    public Instant getAmbiguityDetectedAt() {
        return ambiguityDetectedAt;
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

