package com.voixnova.core.error;

/**
 * DTO representing a standardized error response.
 */
public class ErrorResponse {

    private String errorCode;
    private String message;
    private String correlationId;
    private long timestamp;

    /** Default no-arg constructor. */
    public ErrorResponse() {
    }

    /** All-args constructor. */
    public ErrorResponse(String errorCode, String message, String correlationId, long timestamp) {
        this.errorCode = errorCode;
        this.message = message;
        this.correlationId = correlationId;
        this.timestamp = timestamp;
    }

    // ---- Getters & Setters ----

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

    public String getCorrelationId() {
        return correlationId;
    }

    public void setCorrelationId(String correlationId) {
        this.correlationId = correlationId;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }
}
