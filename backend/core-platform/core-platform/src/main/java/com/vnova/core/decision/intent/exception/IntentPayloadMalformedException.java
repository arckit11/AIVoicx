package com.vnova.core.decision.intent.exception;

import org.springframework.http.HttpStatus;

import com.vnova.core.exception.CoreException;

/**
 * Raised when the AI platform returns an intent payload that cannot be parsed as valid JSON.
 */
public class IntentPayloadMalformedException extends CoreException {

    public IntentPayloadMalformedException(String message, Throwable cause) {
        super("AI_INTENT_PAYLOAD_MALFORMED", message, HttpStatus.BAD_GATEWAY, cause);
    }
}

