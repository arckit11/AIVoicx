package com.vnova.core.validation;

import com.vnova.contracts.action.ActionType;
import com.vnova.core.exception.CoreException;
import com.vnova.core.exception.ErrorCodes;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Validates action payloads based on action type.
 */
@Component
public class PayloadValidator {

    public void validate(ActionType actionType, Map<String, Object> payload) {
        if (payload == null || payload.isEmpty()) {
            throw new CoreException(ErrorCodes.INVALID_PAYLOAD, "Payload must not be empty for action: " + actionType);
        }

        switch (actionType) {
            case ADD_TO_CART -> validateAddToCart(payload);
            case SEARCH_PRODUCT -> validateSearch(payload);
            default -> { /* No extra validation */ }
        }
    }

    private void validateAddToCart(Map<String, Object> payload) {
        if (!payload.containsKey("productId")) {
            throw new CoreException(ErrorCodes.INVALID_PAYLOAD, "ADD_TO_CART requires productId");
        }
    }

    private void validateSearch(Map<String, Object> payload) {
        if (!payload.containsKey("query")) {
            throw new CoreException(ErrorCodes.INVALID_PAYLOAD, "SEARCH_PRODUCT requires query");
        }
    }
}
