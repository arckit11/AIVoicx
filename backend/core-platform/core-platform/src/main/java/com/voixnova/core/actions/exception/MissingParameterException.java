package com.voixnova.core.actions.exception;

import java.util.Collections;
import java.util.List;

/**
 * Thrown when a payload is missing one or more required parameters
 * for a given action type.
 */
public class MissingParameterException extends RuntimeException {

    private final List<String> missingFields;

    public MissingParameterException(List<String> missingFields) {
        super("Missing required fields: " + missingFields);
        this.missingFields = Collections.unmodifiableList(missingFields);
    }

    /**
     * Returns the list of field names that were missing from the payload.
     *
     * @return an unmodifiable list of missing field names
     */
    public List<String> getMissingFields() {
        return missingFields;
    }
}
