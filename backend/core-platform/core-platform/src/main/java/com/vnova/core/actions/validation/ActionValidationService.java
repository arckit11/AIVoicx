package com.vnova.core.actions.validation;

import com.vnova.contracts.action.ActionType;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.Locale;
import java.util.Map;

/**
 * Service to validate action strings against the ActionType enum.
 */
@Service
public class ActionValidationService {

    /**
     * Checks if the given action name is a valid ActionType.
     *
     * @param action the action name to validate
     * @return true if valid, false otherwise
     */
    private static final Map<String, ActionType> ACTION_ALIASES = Map.of(
            "SEARCH_PRODUCTS", ActionType.CATALOG_SEARCH
    );

    public boolean isValidAction(String action) {
        String normalized = normalizeAction(action);
        if (normalized == null) {
            return false;
        }
        if (ACTION_ALIASES.containsKey(normalized)) {
            return true;
        }
        try {
            ActionType.valueOf(normalized);
            return true;
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private String normalizeAction(String action) {
        if (action == null || action.isBlank()) {
            return null;
        }
        return action.trim().replace('-', '_').replace(' ', '_').toUpperCase(Locale.ROOT);
    }
}
