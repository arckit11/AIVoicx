package com.vnova.llm.response;

import com.vnova.contracts.action.ActionType;
import org.springframework.stereotype.Component;

/**
 * Validates the structured {@link LLMResponse} to ensure it contains required
 * fields and preventing hallucinations by checking actions against known types.
 */
@Component
public class LLMResponseValidator {

    /**
     * Validates that the provided LLMResponse is well-formed and legitimate.
     *
     * @param response the structured response to validate
     * @throws LLMResponseValidationException if validation fails
     */
    public void validate(LLMResponse response) {
        if (response == null) {
            throw new LLMResponseValidationException("LLMResponse cannot be null");
        }

        // 1. Ensure required fields are present
        if (response.getIntent() == null || response.getIntent().isBlank()) {
            throw new LLMResponseValidationException("LLMResponse intent cannot be null or empty");
        }
        if (response.getAction() == null || response.getAction().isBlank()) {
            throw new LLMResponseValidationException("LLMResponse action cannot be null or empty");
        }
        if (response.getParameters() == null) {
            throw new LLMResponseValidationException("LLMResponse parameters map cannot be null");
        }

        // 2. Validate against ActionEnum / ActionType
        try {
            ActionType.valueOf(response.getAction().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new LLMResponseValidationException(
                    "Hallucination detected: Action '" + response.getAction() + "' does not exist in ActionType enum",
                    e);
        }

        // 3. Schema checks (basic parameter type/existence checks could go here
        // depending on the ActionType)
        // For example, if action is SEARCH_PRODUCT, maybe a "query" param is required.
        // This is a placeholder for more advanced schema validation logic.
        if (response.getAction().equalsIgnoreCase(ActionType.ADD_TO_CART.name())) {
            if (!response.getParameters().containsKey("productId")) {
                throw new LLMResponseValidationException(
                        "Validation failed: ADD_TO_CART requires a 'productId' parameter");
            }
        }
    }
}
