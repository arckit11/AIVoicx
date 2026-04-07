package com.vnova.core.decision.intent;

import org.springframework.stereotype.Service;

import com.vnova.core.decision.intent.event.IntentEventPublisher;

/**
 * Orchestrates intent interpretation in Core: validate -> parse -> normalize -> emit observability event.
 *
 * <p>This service is the intended decision-pipeline entrypoint so downstream components never see raw AI payloads.</p>
 */
@Service
public class IntentInterpretationService {

    private final IntentValidationService validationService;
    private final IntentNormalizationService normalizationService;
    private final IntentEventPublisher eventPublisher;

    public IntentInterpretationService(
            IntentValidationService validationService,
            IntentNormalizationService normalizationService,
            IntentEventPublisher eventPublisher) {
        this.validationService = validationService;
        this.normalizationService = normalizationService;
        this.eventPublisher = eventPublisher;
    }

    public NormalizedIntent interpretJson(String json) {
        ParsedIntent parsed = validationService.validateAndParseJson(json);
        NormalizedIntent normalized = normalizationService.normalize(parsed);
        eventPublisher.publishInterpreted(normalized);
        return normalized;
    }
}

