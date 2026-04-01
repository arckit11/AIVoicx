package com.vnova.core.decision.intent.exception;

import org.springframework.http.HttpStatus;

import com.vnova.core.exception.CoreException;

/**
 * Raised when the AI platform returns a structurally valid payload that fails deterministic validation rules.
 */
public class IntentPayloadValidationException extends CoreException {

    public IntentPayloadValidationException(String message) {
        super("AI_INTENT_PAYLOAD_INVALID", message, HttpStatus.BAD_GATEWAY);
    }
}

