package com.vnova.core.decision.routing;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.vnova.core.decision.intent.ambiguity.AmbiguousIntent;
import com.vnova.core.decision.intent.ambiguity.DecisionIntent;
import com.vnova.core.decision.intent.ambiguity.RoutableIntent;
import com.vnova.core.decision.intent.event.RoutingDecisionOutcome;

/**
 * Minimal deterministic router that blocks ambiguous intents and allows routable intents to proceed.
 *
 * <p>This class performs no execution; it only returns a deterministic routing result.</p>
 */
@Service
public class DefaultDecisionRouter implements DecisionRouter {

    private final Clock clock;

    @Autowired
    public DefaultDecisionRouter() {
        this(Clock.systemUTC());
    }

    DefaultDecisionRouter(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "Clock must not be null");
    }

    @Override
    public RoutingResult route(DecisionIntent intent) {
        Objects.requireNonNull(intent, "DecisionIntent must not be null");

        Instant decidedAt = Instant.now(clock);

        if (intent instanceof RoutableIntent routable) {
            var normalized = routable.intent();
            return new RoutingResult(
                    RoutingDecisionOutcome.ROUTED,
                    normalized.action(),
                    normalized.confidence(),
                    decidedAt,
                    Set.of());
        }

        if (intent instanceof AmbiguousIntent ambiguous) {
            var normalized = ambiguous.original();
            return new RoutingResult(
                    RoutingDecisionOutcome.BLOCKED_AMBIGUOUS,
                    normalized.action(),
                    normalized.confidence(),
                    decidedAt,
                    ambiguous.evaluation().reasons());
        }

        throw new IllegalStateException("Unknown DecisionIntent implementation: " + intent.getClass().getName());
    }
}

