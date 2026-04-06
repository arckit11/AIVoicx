package com.vnova.llm.response;

import com.vnova.contracts.action.ActionType;
import org.springframework.stereotype.Component;

@Component
public class LLMResponseValidator {

    public void validate(LLMResponse response) {
        if (response == null) {
            throw new LLMResponseValidationException("LLMResponse cannot be null");
        }
        if (response.getIntent() == null || response.getIntent().isBlank()) {
            throw new LLMResponseValidationException("LLMResponse intent cannot be null or empty");
        }
        if (response.getAction() == null || response.getAction().isBlank()) {
            throw new LLMResponseValidationException("LLMResponse action cannot be null or empty");
        }
        if (response.getParameters() == null) {
            throw new LLMResponseValidationException("LLMResponse parameters map cannot be null");
        }

        try {
            ActionType.valueOf(response.getAction().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new LLMResponseValidationException(
                    "Hallucination detected: Action '" + response.getAction() + "' does not exist in ActionType enum",
                    e);
        }

        if (response.getAction().equalsIgnoreCase(ActionType.ADD_TO_CART.name())
                && !response.getParameters().containsKey("productId")) {
            throw new LLMResponseValidationException(
                    "Validation failed: ADD_TO_CART requires a 'productId' parameter");
        }
    }
}
