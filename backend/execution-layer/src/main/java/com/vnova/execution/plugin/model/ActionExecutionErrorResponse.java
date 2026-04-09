package com.vnova.execution.plugin.model;

import java.time.Instant;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Structured error response for action execution validation failures.
 *
 * CONTRACT:
 * - Consistent error format across all validation scenarios
 * - Includes error code for programmatic handling
 * - Includes message for logging/debugging
 * - Includes validation details for client correction
 *
 * ✓ STRUCTURED: Fixed format for error responses
 * ✓ ACTIONABLE: Includes details to fix the error
 * ✓ TRACEABLE: Includes timestamp and error code
 */
@Deprecated
public class ActionExecutionErrorResponse {

    private boolean success;

    @JsonProperty("error_code")
    private String errorCode;

    private String message;

    @JsonProperty("validation_errors")
    private List<String> validationErrors;

    private Instant timestamp;

    @JsonProperty("request_path")
    private String requestPath;

    public ActionExecutionErrorResponse() {
        this.success = false;
        this.timestamp = Instant.now();
    }

    public ActionExecutionErrorResponse(String errorCode, String message) {
        this.success = false;
        this.errorCode = errorCode;
        this.message = message;
        this.timestamp = Instant.now();
    }

    public ActionExecutionErrorResponse(String errorCode, String message, String requestPath) {
        this.success = false;
        this.errorCode = errorCode;
        this.message = message;
        this.requestPath = requestPath;
        this.timestamp = Instant.now();
    }

    public ActionExecutionErrorResponse(String errorCode, String message, List<String> validationErrors) {
        this.success = false;
        this.errorCode = errorCode;
        this.message = message;
        this.validationErrors = validationErrors;
        this.timestamp = Instant.now();
    }

    public ActionExecutionErrorResponse(String errorCode, String message, List<String> validationErrors, String requestPath) {
        this.success = false;
        this.errorCode = errorCode;
        this.message = message;
        this.validationErrors = validationErrors;
        this.requestPath = requestPath;
        this.timestamp = Instant.now();
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public void setErrorCode(String errorCode) {
        this.errorCode = errorCode;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public List<String> getValidationErrors() {
        return validationErrors;
    }

    public void setValidationErrors(List<String> validationErrors) {
        this.validationErrors = validationErrors;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Instant timestamp) {
        this.timestamp = timestamp;
    }

    public String getRequestPath() {
        return requestPath;
    }

    public void setRequestPath(String requestPath) {
        this.requestPath = requestPath;
    }

    @Override
    public String toString() {
        return "ActionExecutionErrorResponse{" +
                "success=" + success +
                ", errorCode='" + errorCode + '\'' +
                ", message='" + message + '\'' +
                ", validationErrorsCount=" + (validationErrors != null ? validationErrors.size() : 0) +
                ", timestamp=" + timestamp +
                '}';
    }
}
