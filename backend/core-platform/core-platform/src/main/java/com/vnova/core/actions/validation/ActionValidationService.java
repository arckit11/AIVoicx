package com.vnova.core.actions.validation;

import com.vnova.contracts.action.ActionType;
import org.springframework.stereotype.Service;

import java.util.Arrays;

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
    public boolean isValidAction(String action) {
        if (action == null || action.isBlank()) {
            return false;
        }
        return Arrays.stream(ActionType.values())
                .anyMatch(type -> type.name().equalsIgnoreCase(action));
    }
}
