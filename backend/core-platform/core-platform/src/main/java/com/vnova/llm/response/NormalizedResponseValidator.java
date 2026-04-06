package com.vnova.llm.response;

import java.util.Map;

/**
 * Validates the fields of a NormalizedLLMResponse to ensure it follows the
 * platform schema.
 * Rejects responses with missing intents, missing actions, or invalid
 * parameters.
 */
public class NormalizedResponseValidator {

    /**
     * Validates the given NormalizedLLMResponse against required platform rules.
     *
     * @param response the vendor-independent normalized response to validate
     * @throws LLMResponseValidationException if validation rules fail
     */
    public void validate(NormalizedLLMResponse response) {
        if (response == null) {
            throw new LLMResponseValidationException("NormalizedLLMResponse cannot be null");
        }

        if (response.getIntent() == null || response.getIntent().isBlank()) {
            throw new LLMResponseValidationException("NormalizedLLMResponse 'intent' must exist and cannot be blank");
        }

        if (response.getAction() == null || response.getAction().isBlank()) {
            throw new LLMResponseValidationException("NormalizedLLMResponse 'action' must exist and cannot be blank");
        }

        if (response.getParameters() == null) {
            throw new LLMResponseValidationException(
                    "NormalizedLLMResponse 'parameters' must be a valid object/map and cannot be null");
        }

        // Action validation against business ActionType enums could also go here
    }
}
