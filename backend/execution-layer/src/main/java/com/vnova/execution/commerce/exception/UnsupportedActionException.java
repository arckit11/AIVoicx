package com.vnova.execution.commerce.exception;

/**
 * Thrown when an unsupported or unknown action is received.
 * 
 * SAFETY GUARANTEE:
 * - System NEVER crashes due to unknown actions
 * - All invalid actions are caught and logged
 * - Structured error response returned to client
 * 
 * TRIGGERS:
 * - null action (null pointer check)
 * - Unknown ActionType enum value (should not happen, enum-level protection)
 * - Unsupported action in dispatcher switch-case (default case)
 */
public class UnsupportedActionException extends RuntimeException {
    
    public UnsupportedActionException(String message) {
        super(message);
    }

    public UnsupportedActionException(String message, Throwable cause) {
        super(message, cause);
    }
}
