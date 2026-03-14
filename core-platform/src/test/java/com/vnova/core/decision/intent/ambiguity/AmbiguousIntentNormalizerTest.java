package com.vnova.core.decision.intent.ambiguity;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.vnova.contracts.decision.intent.SupportedIntent;
import com.vnova.core.decision.intent.NormalizedIntent;
import com.vnova.core.decision.intent.event.IntentEventPublisher;
import com.vnova.core.events.EventPublisher;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

class AmbiguousIntentNormalizerTest {

    @Test
    void normalize_nonAmbiguous_returnsRoutableIntent() {
        IntentAmbiguityProperties props = new IntentAmbiguityProperties();
        props.setAmbiguousThreshold(0.10);
        props.setReliableThreshold(0.20);

        IntentAmbiguityDetector detector = new IntentAmbiguityDetector(props);
        Clock fixed = Clock.fixed(Instant.parse("2026-03-11T00:00:00Z"), ZoneOffset.UTC);
        EventPublisher noOp = event -> { /* no-op */ };
        IntentEventPublisher publisher = new IntentEventPublisher(noOp, new SimpleMeterRegistry());
        AmbiguousIntentNormalizer normalizer = new AmbiguousIntentNormalizer(detector, publisher, fixed);

        NormalizedIntent normalized = new NormalizedIntent(
                SupportedIntent.CHECKOUT,
                0.99,
                Instant.parse("2026-03-11T00:00:00Z"),
                Map.of());

        DecisionIntent out = normalizer.normalize(normalized);

        assertThat(out).isInstanceOf(RoutableIntent.class);
        assertThat(((RoutableIntent) out).intent()).isSameAs(normalized);
    }

    @Test
    void normalize_ambiguous_returnsAmbiguousIntentWithMetadata() {
        IntentAmbiguityProperties props = new IntentAmbiguityProperties();
        props.setAmbiguousThreshold(0.90);
        props.setReliableThreshold(0.95);

        IntentAmbiguityDetector detector = new IntentAmbiguityDetector(props);
        Clock fixed = Clock.fixed(Instant.parse("2026-03-11T01:02:03Z"), ZoneOffset.UTC);
        EventPublisher noOp = event -> { /* no-op */ };
        IntentEventPublisher publisher = new IntentEventPublisher(noOp, new SimpleMeterRegistry());
        AmbiguousIntentNormalizer normalizer = new AmbiguousIntentNormalizer(detector, publisher, fixed);

        NormalizedIntent normalized = new NormalizedIntent(
                SupportedIntent.CHECKOUT,
                0.10,
                Instant.parse("2026-03-11T00:00:00Z"),
                Map.of());

        DecisionIntent out = normalizer.normalize(normalized);

        assertThat(out).isInstanceOf(AmbiguousIntent.class);
        AmbiguousIntent ambiguous = (AmbiguousIntent) out;
        assertThat(ambiguous.original()).isSameAs(normalized);
        assertThat(ambiguous.evaluation().ambiguous()).isTrue();
        assertThat(ambiguous.flaggedAt()).isEqualTo(Instant.parse("2026-03-11T01:02:03Z"));
    }
}
