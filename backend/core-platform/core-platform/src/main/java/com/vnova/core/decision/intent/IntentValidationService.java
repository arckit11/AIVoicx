package com.vnova.core.decision.intent;

import java.util.Map;

import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vnova.contracts.decision.intent.IntentPayload;
import com.vnova.contracts.decision.intent.SupportedIntent;
import com.vnova.core.decision.intent.exception.IntentPayloadMalformedException;
import com.vnova.core.decision.intent.exception.IntentPayloadValidationException;

/**
 * Deterministic validation gate for AI-provided intent payloads.
 *
 * <p>This service enforces that Core only proceeds with supported intents and well-formed entity maps.
 * It performs no reasoning/NLP and does not call any AI services.</p>
 *
 * <p>Validation is intended to run immediately after deserialization and before any normalization/routing.</p>
 */
@Service
public class IntentValidationService {

    private static final int MAX_ENTITY_DEPTH = 20;
    private static final int MAX_ENTITY_ITEMS = 5_000;

    private final ObjectMapper objectMapper;
    private final IntentParsingService parsingService;

    public IntentValidationService(ObjectMapper objectMapper, IntentParsingService parsingService) {
        this.objectMapper = objectMapper;
        this.parsingService = parsingService;
    }

    /**
     * Strictly deserializes, validates, and parses JSON produced by the AI platform into a routing-ready intent.
     *
     * @throws IntentPayloadMalformedException   when JSON cannot be deserialized into {@link IntentPayload}
     * @throws IntentPayloadValidationException  when the payload violates deterministic validation rules
     */
    public ParsedIntent validateAndParseJson(String json) {
        if (json == null || json.isBlank()) {
            throw new IntentPayloadValidationException("AI intent payload content must not be blank");
        }
        IntentPayload payload;
        try {
            payload = objectMapper.readValue(json, IntentPayload.class);
        } catch (Exception ex) {
            throw new IntentPayloadMalformedException("AI intent payload is not valid JSON", ex);
        }
        return validateAndParse(payload);
    }

    /**
     * Validates and parses a structured {@link IntentPayload}.
     *
     * @throws IntentPayloadValidationException when the payload violates deterministic validation rules
     */
    public ParsedIntent validateAndParse(IntentPayload payload) {
        validate(payload);
        ParsedIntent parsed = parsingService.parse(payload);
        if (parsed.intent() == SupportedIntent.UNSUPPORTED) {
            throw new IntentPayloadValidationException("Unsupported intent: '" + parsed.rawIntentName() + '\'');
        }
        return parsed;
    }

    public void validate(IntentPayload payload) {
        if (payload == null) {
            throw new IntentPayloadValidationException("AI intent payload must not be null");
        }
        if (payload.intentName() == null || payload.intentName().isBlank()) {
            throw new IntentPayloadValidationException("AI intent payload intentName must be present");
        }
        if (payload.confidence() == null) {
            throw new IntentPayloadValidationException("AI intent payload confidence must be present");
        }
        double confidence = payload.confidence();
        if (Double.isNaN(confidence) || Double.isInfinite(confidence)) {
            throw new IntentPayloadValidationException("AI intent payload confidence must be a finite number");
        }
        if (confidence < 0.0 || confidence > 1.0) {
            throw new IntentPayloadValidationException("AI intent payload confidence must be between 0.0 and 1.0");
        }
        validateEntities(payload.entities());
    }

    private static void validateEntities(Map<String, Object> entities) {
        if (entities == null || entities.isEmpty()) {
            return;
        }

        int[] itemCount = new int[] { 0 };
        validateEntityMap(entities, 0, itemCount);
    }

    private static void validateEntityMap(Map<?, ?> map, int depth, int[] itemCount) {
        if (depth >= MAX_ENTITY_DEPTH) {
            throw new IntentPayloadValidationException("AI intent payload entities exceed max nesting depth");
        }
        for (var entry : map.entrySet()) {
            itemCount[0]++;
            if (itemCount[0] > MAX_ENTITY_ITEMS) {
                throw new IntentPayloadValidationException("AI intent payload entities exceed max size");
            }

            if (!(entry.getKey() instanceof String key) || key.isBlank()) {
                throw new IntentPayloadValidationException("AI intent payload entities must have non-blank string keys");
            }
            validateEntityValue(entry.getValue(), depth + 1, itemCount);
        }
    }

    private static void validateEntityValue(Object value, int depth, int[] itemCount) {
        if (value == null) {
            return;
        }
        if (value instanceof String || value instanceof Boolean) {
            return;
        }
        if (value instanceof Integer || value instanceof Long || value instanceof Short || value instanceof Byte) {
            return;
        }
        if (value instanceof Double d) {
            if (Double.isNaN(d) || Double.isInfinite(d)) {
                throw new IntentPayloadValidationException("AI intent payload entities must not contain NaN/Infinity");
            }
            return;
        }
        if (value instanceof Float f) {
            if (Float.isNaN(f) || Float.isInfinite(f)) {
                throw new IntentPayloadValidationException("AI intent payload entities must not contain NaN/Infinity");
            }
            return;
        }
        if (value instanceof Number) {
            return;
        }
        if (value instanceof Map<?, ?> nested) {
            validateEntityMap(nested, depth, itemCount);
            return;
        }
        if (value instanceof Iterable<?> iterable) {
            validateEntityIterable(iterable, depth, itemCount);
            return;
        }
        if (value instanceof Object[] array) {
            validateEntityIterable(java.util.List.of(array), depth, itemCount);
            return;
        }
        throw new IntentPayloadValidationException("AI intent payload entities contain unsupported value type: " + value.getClass().getName());
    }

    private static void validateEntityIterable(Iterable<?> iterable, int depth, int[] itemCount) {
        if (depth >= MAX_ENTITY_DEPTH) {
            throw new IntentPayloadValidationException("AI intent payload entities exceed max nesting depth");
        }
        for (Object item : iterable) {
            itemCount[0]++;
            if (itemCount[0] > MAX_ENTITY_ITEMS) {
                throw new IntentPayloadValidationException("AI intent payload entities exceed max size");
            }
            validateEntityValue(item, depth + 1, itemCount);
        }
    }
}
