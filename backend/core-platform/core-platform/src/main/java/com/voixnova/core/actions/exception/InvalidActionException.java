package com.voixnova.core.actions.exception;

/**
 * Thrown when an invalid action is requested.
 */
public class InvalidActionException extends RuntimeException {
    public InvalidActionException(String message) {
        super(message);
    }
}
