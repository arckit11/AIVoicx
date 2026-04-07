package com.voixnova.core.actions.exception;

import java.util.List;

/**
 * Raised when one or more required payload fields are missing.
 */
public class MissingParameterException extends RuntimeException {

    private final List<String> missingFields;

    public MissingParameterException(List<String> missingFields) {
        super("Missing required fields: " + missingFields);
        this.missingFields = List.copyOf(missingFields);
    }

    public List<String> getMissingFields() {
        return missingFields;
    }
}
