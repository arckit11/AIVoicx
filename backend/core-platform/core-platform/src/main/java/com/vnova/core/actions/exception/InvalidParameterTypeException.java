package com.vnova.core.actions.exception;

import com.vnova.core.exception.CoreException;
import org.springframework.http.HttpStatus;

/**
 * Thrown when an action parameter is of the wrong type.
 */
public class InvalidParameterTypeException extends CoreException {

    private final String fieldName;
    private final String expectedType;
    private final String actualType;

    public InvalidParameterTypeException(String fieldName, String expectedType, String actualType) {
        super("INVALID_PARAMETER_TYPE", 
              String.format("Parameter '%s' expected type '%s' but got '%s'", fieldName, expectedType, actualType), 
              HttpStatus.BAD_REQUEST);
        this.fieldName = fieldName;
        this.expectedType = expectedType;
        this.actualType = actualType;
    }

    public String getParameterName() {
        return fieldName;
    }

    public String getExpectedType() {
        return expectedType;
    }

    public String getActualType() {
        return actualType;
    }
}
