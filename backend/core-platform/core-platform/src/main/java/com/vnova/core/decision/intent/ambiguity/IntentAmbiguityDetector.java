package com.vnova.core.decision.intent.ambiguity;

import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

import org.springframework.stereotype.Service;

import com.vnova.contracts.decision.intent.SupportedIntent;
import com.vnova.core.decision.intent.NormalizedIntent;

/**
 * Deterministically evaluates whether a normalized intent is ambiguous for routing.
 *
 * <p>No AI calls, no NLP, no probabilistic logic beyond fixed thresholds.</p>
 */
@Service
public class IntentAmbiguityDetector {

    private final IntentAmbiguityProperties properties;

    public IntentAmbiguityDetector(IntentAmbiguityProperties properties) {
        this.properties = Objects.requireNonNull(properties, "IntentAmbiguityProperties must not be null");
        if (properties.getAmbiguousThreshold() > properties.getReliableThreshold()) {
            throw new IllegalArgumentException("Ambiguous threshold must be <= reliable threshold");
        }
    }

    public AmbiguityEvaluation evaluate(NormalizedIntent normalized) {
        Objects.requireNonNull(normalized, "NormalizedIntent must not be null");

        SupportedIntent intent = normalized.action();
        double confidence = normalized.confidence();

        var reasons = EnumSet.noneOf(AmbiguityReason.class);
        var missingEntities = new TreeSet<String>();

        if (intent == null || !intent.isSupported()) {
            reasons.add(AmbiguityReason.UNSUPPORTED_INTENT);
        }

        if (Double.isNaN(confidence) || Double.isInfinite(confidence) || confidence < properties.getAmbiguousThreshold()) {
            reasons.add(AmbiguityReason.LOW_CONFIDENCE);
        }

        List<String> required = requiredEntitiesFor(intent);
        for (String key : required) {
            if (key == null || key.isBlank()) {
                continue;
            }
            Object value = normalized.payload() != null ? normalized.payload().get(key) : null;
            if (!isPresent(value)) {
                missingEntities.add(key);
                continue;
            }
            if (isInvalidValue(value)) {
                reasons.add(AmbiguityReason.INVALID_REQUIRED_ENTITY_VALUE);
            }
        }
        if (!missingEntities.isEmpty()) {
            reasons.add(AmbiguityReason.MISSING_REQUIRED_ENTITIES);
        }

        boolean ambiguous = !reasons.isEmpty()
                || (confidence < properties.getReliableThreshold() && !required.isEmpty());

        return new AmbiguityEvaluation(
                intent,
                ambiguous,
                Collections.unmodifiableSet(reasons),
                Collections.unmodifiableSet(missingEntities));
    }

    private List<String> requiredEntitiesFor(SupportedIntent intent) {
        if (intent == null) {
            return List.of();
        }
        var map = properties.getRequiredEntities();
        if (map == null) {
            return List.of();
        }
        List<String> required = map.get(intent);
        return required != null ? required : List.of();
    }

    private static boolean isPresent(Object value) {
        if (value == null) {
            return false;
        }
        if (value instanceof String s) {
            return !s.isBlank();
        }
        if (value instanceof Iterable<?> it) {
            return it.iterator().hasNext();
        }
        if (value instanceof Object[] arr) {
            return arr.length > 0;
        }
        if (value instanceof java.util.Map<?, ?> m) {
            return !m.isEmpty();
        }
        return true;
    }

    private static boolean isInvalidValue(Object value) {
        if (value instanceof Double d) {
            return Double.isNaN(d) || Double.isInfinite(d);
        }
        if (value instanceof Float f) {
            return Float.isNaN(f) || Float.isInfinite(f);
        }
        return false;
    }
}
