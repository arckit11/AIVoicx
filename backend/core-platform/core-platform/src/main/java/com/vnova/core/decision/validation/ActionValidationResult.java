package com.vnova.core.decision.validation;

/**
 * Deterministic action-validation output.
 */
public record ActionValidationResult(
        boolean passed,
        String errorCode,
        String errorMessage
) {
    public static ActionValidationResult pass() {
        return new ActionValidationResult(true, null, null);
    }

    public static ActionValidationResult fail(String errorCode, String errorMessage) {
        return new ActionValidationResult(false, errorCode, errorMessage);
    }
}
