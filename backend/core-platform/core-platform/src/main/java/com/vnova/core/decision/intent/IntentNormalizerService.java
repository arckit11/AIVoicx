package com.vnova.core.decision.intent;

import java.util.Objects;

import org.springframework.stereotype.Service;

import com.vnova.contracts.decision.intent.IntentPayload;
import com.vnova.core.decision.intent.dto.IntentRequest;

/**
 * Deterministic transformer from raw structured AI intent response into Core's normalized intent model.
 *
 * <p>No reasoning, no NLP, no AI calls.</p>
 */
@Service
public class IntentNormalizerService {

    private final IntentValidationService validationService;
    private final IntentNormalizationService normalizationService;

    public IntentNormalizerService(
            IntentValidationService validationService,
            IntentNormalizationService normalizationService) {
        this.validationService = Objects.requireNonNull(validationService, "IntentValidationService must not be null");
        this.normalizationService = Objects.requireNonNull(normalizationService, "IntentNormalizationService must not be null");
    }

    public NormalizedIntent normalize(IntentRequest request) {
        Objects.requireNonNull(request, "IntentRequest must not be null");
        IntentPayload payload = new IntentPayload(request.intentName(), request.confidence(), request.entities());
        ParsedIntent parsed = validationService.validateAndParse(payload);
        return normalizationService.normalize(parsed);
    }
}

