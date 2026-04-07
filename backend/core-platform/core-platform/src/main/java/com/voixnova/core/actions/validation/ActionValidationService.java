package com.voixnova.core.actions.validation;

import org.springframework.stereotype.Service;

import com.voixnova.core.actions.ActionType;

/**
 * Validates whether incoming action strings map to a supported action enum.
 */
@Service
public class ActionValidationService {

    public boolean isValidAction(String action) {
        if (action == null || action.isBlank()) {
            return false;
        }

        try {
            ActionType.valueOf(action);
            return true;
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }
}
