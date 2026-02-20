package com.vnova.core.validation;

import com.vnova.contracts.action.ActionType;
import com.vnova.core.exception.CoreException;
import com.vnova.core.exception.ErrorCodes;
import org.springframework.stereotype.Component;

/**
 * Validates that an action type is recognized and supported.
 */
@Component
public class ActionValidator {

    public void validate(ActionType actionType) {
        if (actionType == null || actionType == ActionType.UNKNOWN) {
            throw new CoreException(ErrorCodes.UNSUPPORTED_ACTION, "Unsupported or unknown action type");
        }
    }
}
