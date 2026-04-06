package com.voixnova.core.actions.validation;

import com.voixnova.core.actions.ActionType;
import org.springframework.stereotype.Service;

/**
 * Service for validating platform actions.
 */
@Service
public class ActionValidationService {

    /**
     * Validates whether a requested action exists in the ActionType enum.
     *
     * @param action The action string to validate.
     * @return true if valid, false otherwise.
     */
    public boolean isValidAction(String action) {
        if (action == null) {
            return false;
        }
        try {
            ActionType.valueOf(action);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
