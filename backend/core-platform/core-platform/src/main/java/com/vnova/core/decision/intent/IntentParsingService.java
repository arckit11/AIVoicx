package com.vnova.core.decision.intent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vnova.contracts.decision.intent.IntentPayload;
import com.vnova.contracts.decision.intent.SupportedIntent;
import com.vnova.contracts.llm.LLMResponse;
import com.vnova.core.decision.intent.exception.IntentPayloadMalformedException;

/**
 * Parses a structured {@link IntentPayload} into a deterministic representation for Core routing.
 *
 * <p>Responsibilities:</p>
 * <ul>
 *     <li>Extract {@code intentName}, {@code confidence}, and {@code entities} from the AI payload</li>
 *     <li>Convert the intent name into {@link SupportedIntent} (unknown values become {@link SupportedIntent#UNSUPPORTED})</li>
 *     <li>Harden against malformed/incomplete payloads without performing any NLP or reasoning</li>
 *     <li>Produce an immutable, routing-ready {@link ParsedIntent} for downstream normalization</li>
 * </ul>
 *
 * <p>Integration point: may be used directly after the LLM abstraction layer when the AI platform emits
 * JSON content that deserializes into {@link IntentPayload}.</p>
 */
@Service
public class IntentParsingService {

    private static final int MAX_ENTITY_DEPTH = 20;

    private final ObjectMapper objectMapper;

    public IntentParsingService(ObjectMapper objectMapper) {
        this.objectMapper = Objects.requireNonNull(objectMapper, "ObjectMapper must not be null");
    }

    public ParsedIntent parse(IntentPayload payload) {
        if (payload == null) {
            return new ParsedIntent("", SupportedIntent.UNSUPPORTED, 0.0, Map.of());
        }

        String rawIntentName = normalizeIntentName(payload.intentName());
        SupportedIntent intent = SupportedIntent.fromIntentName(rawIntentName);
        double confidence = normalizeConfidence(payload.confidence());
        Map<String, Object> entities = freezeEntities(payload.entities());

        return new ParsedIntent(rawIntentName, intent, confidence, entities);
    }

    /**
     * Convenience adapter for the LLM abstraction response pipeline when the AI platform emits structured JSON.
     * Malformed/unparseable content deterministically maps to {@link SupportedIntent#UNSUPPORTED}.
     */
    public ParsedIntent parse(LLMResponse response) {
        return parseFromJson(response != null ? response.getContent() : null);
    }

    /**
     * Parses a JSON string into an {@link IntentPayload} and then into a {@link ParsedIntent}.
     * Malformed/unparseable content deterministically maps to {@link SupportedIntent#UNSUPPORTED}.
     */
    public ParsedIntent parseFromJson(String json) {
        if (json == null || json.isBlank()) {
            throw new IntentPayloadMalformedException("AI intent payload content must not be blank", null);
        }
        try {
            return parse(objectMapper.readValue(json, IntentPayload.class));
        } catch (Exception ex) {
            throw new IntentPayloadMalformedException("AI intent payload is not valid JSON", ex);
        }
    }

    private static String normalizeIntentName(String raw) {
        return raw == null ? "" : raw.trim();
    }

    private static double normalizeConfidence(double confidence) {
        if (Double.isNaN(confidence) || Double.isInfinite(confidence)) {
            return 0.0;
        }
        if (confidence <= 0.0) {
            return 0.0;
        }
        if (confidence >= 1.0) {
            return 1.0;
        }
        return confidence;
    }

    private static double normalizeConfidence(Double confidence) {
        if (confidence == null) {
            return 0.0;
        }
        return normalizeConfidence(confidence.doubleValue());
    }

    private static Map<String, Object> freezeEntities(Map<String, Object> entities) {
        if (entities == null || entities.isEmpty()) {
            return Map.of();
        }

        var out = new LinkedHashMap<String, Object>(entities.size());
        for (var entry : entities.entrySet()) {
            String key = normalizeEntityKey(entry.getKey());
            if (key.isEmpty()) {
                continue;
            }
            out.put(key, freezeValue(entry.getValue(), 0));
        }
        return Collections.unmodifiableMap(out);
    }

    private static String normalizeEntityKey(String key) {
        if (key == null) {
            return "";
        }
        String trimmed = key.trim();
        return trimmed.isEmpty() ? "" : trimmed;
    }

    private static Object freezeValue(Object value, int depth) {
        if (value == null) {
            return null;
        }
        if (depth >= MAX_ENTITY_DEPTH) {
            return value;
        }

        if (value instanceof Map<?, ?> map) {
            var frozen = new LinkedHashMap<String, Object>();
            for (var entry : map.entrySet()) {
                if (!(entry.getKey() instanceof String rawKey)) {
                    continue;
                }
                String key = normalizeEntityKey(rawKey);
                if (key.isEmpty()) {
                    continue;
                }
                frozen.put(key, freezeValue(entry.getValue(), depth + 1));
            }
            return Collections.unmodifiableMap(frozen);
        }

        if (value instanceof Iterable<?> iterable) {
            var list = new ArrayList<>();
            for (Object item : iterable) {
                list.add(freezeValue(item, depth + 1));
            }
            return Collections.unmodifiableList(list);
        }

        if (value instanceof Object[] array) {
            var list = new ArrayList<>(array.length);
            for (Object item : array) {
                list.add(freezeValue(item, depth + 1));
            }
            return Collections.unmodifiableList(list);
        }

        return value;
    }
}
