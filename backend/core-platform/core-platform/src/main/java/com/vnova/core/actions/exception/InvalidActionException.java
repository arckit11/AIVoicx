package com.vnova.core.actions.exception;

import com.vnova.core.exception.CoreException;
import org.springframework.http.HttpStatus;

/**
 * Thrown when an requested action is not supported or cannot be executed in the current context.
 */
public class InvalidActionException extends CoreException {

    public InvalidActionException(String action) {
        super("INVALID_ACTION", "Action not supported or invalid: " + action, HttpStatus.BAD_REQUEST);
    }

    public InvalidActionException(String action, String message) {
        super("INVALID_ACTION", action + ": " + message, HttpStatus.BAD_REQUEST);
    }
}
