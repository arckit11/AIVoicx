package com.vnova.core.decision.intent;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.vnova.core.decision.intent.ambiguity.AmbiguousIntent;
import com.vnova.core.decision.intent.ambiguity.AmbiguousIntentNormalizer;
import com.vnova.core.decision.intent.ambiguity.DecisionIntent;
import com.vnova.core.decision.intent.dto.IntentRequest;
import com.vnova.core.decision.intent.event.IntentEventPublisher;
import com.vnova.core.decision.intent.event.RoutingDecisionOutcome;

/**
 * Single deterministic entrypoint for preparing decision-layer inputs from AI intent JSON.
 *
 * <p>Enforces the pipeline:</p>
 * <ol>
 *     <li>validate + parse</li>
 *     <li>normalize</li>
 *     <li>ambiguity-normalize (must occur before routing)</li>
 *     <li>emit observability events (best-effort; must not affect routing)</li>
 * </ol>
 */
@Service
public class IntentDecisionPipelineService {

    private final IntentInterpretationService interpretationService;
    private final AmbiguousIntentNormalizer ambiguousIntentNormalizer;
    private final IntentEventPublisher eventPublisher;
    private final Clock clock;
    private final IntentNormalizerService normalizerService;

    @Autowired
    public IntentDecisionPipelineService(
            IntentInterpretationService interpretationService,
            AmbiguousIntentNormalizer ambiguousIntentNormalizer,
            IntentEventPublisher eventPublisher,
            IntentNormalizerService normalizerService) {
        this(interpretationService, ambiguousIntentNormalizer, eventPublisher, normalizerService, Clock.systemUTC());
    }

    IntentDecisionPipelineService(
            IntentInterpretationService interpretationService,
            AmbiguousIntentNormalizer ambiguousIntentNormalizer,
            IntentEventPublisher eventPublisher,
            IntentNormalizerService normalizerService,
            Clock clock) {
        this.interpretationService = Objects.requireNonNull(interpretationService, "IntentInterpretationService must not be null");
        this.ambiguousIntentNormalizer = Objects.requireNonNull(ambiguousIntentNormalizer, "AmbiguousIntentNormalizer must not be null");
        this.eventPublisher = Objects.requireNonNull(eventPublisher, "IntentEventPublisher must not be null");
        this.normalizerService = Objects.requireNonNull(normalizerService, "IntentNormalizerService must not be null");
        this.clock = Objects.requireNonNull(clock, "Clock must not be null");
    }

    /**
     * Prepares the intent for deterministic decision routing.
     *
     * <p>Downstream routing must accept only {@link DecisionIntent}.</p>
     */
    public DecisionIntent prepare(String aiIntentJson) {
        NormalizedIntent normalized = interpretationService.interpretJson(aiIntentJson);
        DecisionIntent decisionIntent = ambiguousIntentNormalizer.normalize(normalized);

        RoutingDecisionOutcome outcome = decisionIntent instanceof AmbiguousIntent
                ? RoutingDecisionOutcome.BLOCKED_AMBIGUOUS
                : RoutingDecisionOutcome.ROUTED;

        eventPublisher.publishRoutingDecision(normalized, outcome, Instant.now(clock));
        return decisionIntent;
    }

    public DecisionIntent prepare(IntentRequest request) {
        NormalizedIntent normalized = normalizerService.normalize(request);
        DecisionIntent decisionIntent = ambiguousIntentNormalizer.normalize(normalized);

        RoutingDecisionOutcome outcome = decisionIntent instanceof AmbiguousIntent
                ? RoutingDecisionOutcome.BLOCKED_AMBIGUOUS
                : RoutingDecisionOutcome.ROUTED;

        eventPublisher.publishRoutingDecision(normalized, outcome, Instant.now(clock));
        return decisionIntent;
    }
}
