package com.vnova.core.actions.exception;

import com.vnova.core.exception.CoreException;
import org.springframework.http.HttpStatus;
import java.util.List;

/**
 * Thrown when one or more required action parameters are missing from the payload.
 */
public class MissingParameterException extends CoreException {

    private final List<String> missingFields;

    public MissingParameterException(List<String> missingFields) {
        super("MISSING_PARAMETER", 
              "Missing required parameters: " + String.join(", ", missingFields), 
              HttpStatus.BAD_REQUEST);
        this.missingFields = missingFields;
    }

    public List<String> getMissingFields() {
        return missingFields;
    }
}
