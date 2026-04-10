package com.vnova.core.decision.validation;

import com.vnova.core.decision.model.NormalizedIntent;
import com.vnova.contracts.action.ActionType;
import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Map;

/**
 * Default deterministic action validator for decision orchestration.
 */
@Component
public class DefaultActionValidator implements ActionValidator {

    @Override
    public ActionValidationResult validate(NormalizedIntent normalizedIntent) {
        if (normalizedIntent == null) {
            return ActionValidationResult.fail("INTENT_MISSING", "NormalizedIntent must not be null");
        }
        if (isBlank(normalizedIntent.tenantId())) {
            return ActionValidationResult.fail("TENANT_MISSING", "tenantId must not be blank");
        }
        if (isBlank(normalizedIntent.sessionId())) {
            return ActionValidationResult.fail("SESSION_MISSING", "sessionId must not be blank");
        }
        if (isBlank(normalizedIntent.requestId())) {
            return ActionValidationResult.fail("REQUEST_MISSING", "requestId must not be blank");
        }
        if (normalizedIntent.actionType() == null) {
            return ActionValidationResult.fail("ACTION_MISSING", "actionType must not be null");
        }
        if (hasInvalidKeys(normalizedIntent.actionPayload())) {
            return ActionValidationResult.fail("PAYLOAD_INVALID_KEY",
                    "actionPayload contains null keys");
        }
        if (containsSensitiveControlKeys(normalizedIntent.actionPayload())) {
            return ActionValidationResult.fail("PAYLOAD_FORBIDDEN_KEY",
                    "actionPayload contains forbidden sensitive control keys");
        }

        return switch (normalizedIntent.actionType()) {
            case CATALOG_SEARCH -> validateCatalogSearch(normalizedIntent.actionPayload());
            case CART_ADD -> validateCartAdd(normalizedIntent.actionPayload());
            case CART_REMOVE -> validateCartRemove(normalizedIntent.actionPayload());
            case CART_VIEW -> validateCartView(normalizedIntent.actionPayload());
            case INITIATE_CHECKOUT -> validateInitiateCheckout(normalizedIntent.actionPayload());
            case GENERAL -> ActionValidationResult.pass();
            default -> ActionValidationResult.fail("UNSUPPORTED_ACTION", "Action not supported in this validator");
        };
    }

    private ActionValidationResult validateCatalogSearch(Map<String, Object> payload) {
        if (isBlank(stringValue(payload.get("query")))) {
            return ActionValidationResult.fail("SEARCH_QUERY_MISSING", "CATALOG_SEARCH requires a non-empty query");
        }
        return ActionValidationResult.pass();
    }

    private ActionValidationResult validateCartAdd(Map<String, Object> payload) {
        if (isBlank(stringValue(payload.get("productId")))) {
            return ActionValidationResult.fail("PRODUCT_ID_MISSING", "CART_ADD requires productId");
        }
        Integer quantity = integerValue(payload.get("quantity"));
        if (quantity == null || quantity < 1) {
            return ActionValidationResult.fail("INVALID_QUANTITY", "CART_ADD requires quantity >= 1");
        }
        return ActionValidationResult.pass();
    }

    private ActionValidationResult validateCartRemove(Map<String, Object> payload) {
        if (isBlank(stringValue(payload.get("productId") != null ? payload.get("productId") : payload.get("skuId")))) {
            return ActionValidationResult.fail("PRODUCT_ID_MISSING", "CART_REMOVE requires productId or skuId");
        }
        return ActionValidationResult.pass();
    }

    private ActionValidationResult validateCartView(Map<String, Object> payload) {
        // CART_VIEW requires no specific payload — session is extracted from context
        return ActionValidationResult.pass();
    }

    /**
     * INITIATE_CHECKOUT validation — no payment data is required or accepted.
     * The checkout session is created from the user's session context.
     */
    private ActionValidationResult validateInitiateCheckout(Map<String, Object> payload) {
        return ActionValidationResult.pass();
    }

    private boolean hasInvalidKeys(Map<String, Object> payload) {
        return payload.keySet().stream().anyMatch(key -> key == null || key.isBlank());
    }

    private boolean containsSensitiveControlKeys(Map<String, Object> payload) {
        for (String key : payload.keySet()) {
            if (key == null) {
                return false;
            }
            String normalized = key.toLowerCase(Locale.ROOT);
            if (normalized.contains("password")
                    || normalized.contains("token")
                    || normalized.contains("secret")
                    || normalized.contains("authorization")) {
                return true;
            }
        }
        return false;
    }

    private String stringValue(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private Integer integerValue(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.intValue();
        }
        try {
            return Integer.parseInt(String.valueOf(value));
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
