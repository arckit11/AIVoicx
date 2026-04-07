package com.voixnova.core.actions.exception;

/**
 * Raised when an action string or action-specific value is invalid.
 */
public class InvalidActionException extends RuntimeException {

    public InvalidActionException(String message) {
        super(message);
    }
}
