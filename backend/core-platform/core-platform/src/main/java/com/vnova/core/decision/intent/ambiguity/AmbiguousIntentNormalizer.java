package com.vnova.core.decision.intent.ambiguity;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.vnova.core.decision.intent.NormalizedIntent;
import com.vnova.core.decision.intent.event.IntentEventPublisher;

/**
 * Ambiguous-intent normalization step.
 *
 * <p>Responsibilities:</p>
 * <ul>
 *     <li>Accept a {@link NormalizedIntent} as input</li>
 *     <li>Evaluate ambiguity deterministically via {@link IntentAmbiguityDetector}</li>
 *     <li>Convert ambiguous cases into {@link AmbiguousIntent} (standardized internal format)</li>
 *     <li>Return non-ambiguous cases as {@link RoutableIntent}</li>
 * </ul>
 *
 * <p>No reasoning, no NLP, no AI calls.</p>
 */
@Service
public class AmbiguousIntentNormalizer {

    private final IntentAmbiguityDetector detector;
    private final Clock clock;
    private final IntentEventPublisher eventPublisher;

    @Autowired
    public AmbiguousIntentNormalizer(IntentAmbiguityDetector detector, IntentEventPublisher eventPublisher) {
        this(detector, eventPublisher, Clock.systemUTC());
    }

    public AmbiguousIntentNormalizer(IntentAmbiguityDetector detector, IntentEventPublisher eventPublisher, Clock clock) {
        this.detector = Objects.requireNonNull(detector, "IntentAmbiguityDetector must not be null");
        this.eventPublisher = Objects.requireNonNull(eventPublisher, "IntentEventPublisher must not be null");
        this.clock = Objects.requireNonNull(clock, "Clock must not be null");
    }

    public DecisionIntent normalize(NormalizedIntent normalizedIntent) {
        Objects.requireNonNull(normalizedIntent, "NormalizedIntent must not be null");

        AmbiguityEvaluation evaluation = detector.evaluate(normalizedIntent);
        if (evaluation.ambiguous()) {
            Instant flaggedAt = Instant.now(clock);
            eventPublisher.publishAmbiguousDetected(normalizedIntent, evaluation, flaggedAt);
            return new AmbiguousIntent(normalizedIntent, evaluation, flaggedAt);
        }
        return new RoutableIntent(normalizedIntent);
    }
}
