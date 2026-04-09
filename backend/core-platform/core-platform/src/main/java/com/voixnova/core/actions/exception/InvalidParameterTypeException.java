package com.voixnova.core.actions.exception;

/**
 * Raised when a payload field is present but has the wrong type.
 */
public class InvalidParameterTypeException extends RuntimeException {

    private final String parameterName;
    private final String expectedType;
    private final String actualType;

    public InvalidParameterTypeException(String parameterName, String expectedType, String actualType) {
        super("Parameter '" + parameterName + "' expected type '" + expectedType + "' but got '" + actualType + "'");
        this.parameterName = parameterName;
        this.expectedType = expectedType;
        this.actualType = actualType;
    }

    public String getParameterName() {
        return parameterName;
    }

    public String getExpectedType() {
        return expectedType;
    }

    public String getActualType() {
        return actualType;
    }
}
