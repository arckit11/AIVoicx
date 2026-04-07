package com.vnova.core.decision.intent;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.vnova.contracts.decision.intent.SupportedIntent;

/**
 * Converts validated, parsed intents into a deterministic internal format for routing and execution.
 *
 * <p>Responsibilities:</p>
 * <ul>
 *     <li>Accept only validated/parsed intent data (no raw AI payloads)</li>
 *     <li>Guarantee deep immutability and deterministic map key ordering for entities</li>
 *     <li>Attach interpretation metadata (timestamp, confidence)</li>
 * </ul>
 *
 * <p>This service performs no NLP, no reasoning, and no AI calls.</p>
 */
@Service
public class IntentNormalizationService {

    private static final int MAX_ENTITY_DEPTH = 20;

    private final Clock clock;

    @Autowired
    public IntentNormalizationService() {
        this(Clock.systemUTC());
    }

    public IntentNormalizationService(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "Clock must not be null");
    }

    public NormalizedIntent normalize(ParsedIntent parsed) {
        Objects.requireNonNull(parsed, "ParsedIntent must not be null");
        SupportedIntent intent = Objects.requireNonNull(parsed.intent(), "SupportedIntent must not be null");
        if (!intent.isSupported()) {
            throw new IllegalArgumentException("Cannot normalize unsupported intent: " + parsed.rawIntentName());
        }

        Instant interpretedAt = Instant.now(clock);
        Map<String, Object> payload = normalizeEntities(parsed.entities());

        return new NormalizedIntent(intent, parsed.confidence(), interpretedAt, payload);
    }

    private static Map<String, Object> normalizeEntities(Map<String, Object> entities) {
        if (entities == null || entities.isEmpty()) {
            return Map.of();
        }
        return Collections.unmodifiableMap(normalizeMap(entities, 0));
    }

    private static Map<String, Object> normalizeMap(Map<?, ?> map, int depth) {
        if (depth >= MAX_ENTITY_DEPTH) {
            return Map.of();
        }
        var out = new TreeMap<String, Object>();
        for (var entry : map.entrySet()) {
            if (!(entry.getKey() instanceof String rawKey)) {
                continue;
            }
            String key = rawKey.trim();
            if (key.isEmpty()) {
                continue;
            }
            out.put(key, normalizeValue(entry.getValue(), depth + 1));
        }
        return out;
    }

    private static Object normalizeValue(Object value, int depth) {
        if (value == null) {
            return null;
        }
        if (depth >= MAX_ENTITY_DEPTH) {
            return value;
        }

        if (value instanceof Map<?, ?> nested) {
            return Collections.unmodifiableMap(normalizeMap(nested, depth));
        }

        if (value instanceof Iterable<?> iterable) {
            var list = new ArrayList<>();
            for (Object item : iterable) {
                list.add(normalizeValue(item, depth + 1));
            }
            return Collections.unmodifiableList(list);
        }

        if (value instanceof Object[] array) {
            var list = new ArrayList<>(array.length);
            for (Object item : array) {
                list.add(normalizeValue(item, depth + 1));
            }
            return Collections.unmodifiableList(list);
        }

        return value;
    }
}
