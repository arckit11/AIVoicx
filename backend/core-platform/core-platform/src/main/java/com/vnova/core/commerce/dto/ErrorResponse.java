package com.vnova.core.commerce.dto;

/**
 * Error response DTO for API error responses.
 * Provides consistent error format across all commerce endpoints.
 */
public class ErrorResponse {
    private int status;
    private String message;
    private String details;
    private long timestamp;

    public ErrorResponse(int status, String message) {
        this.status = status;
        this.message = message;
        this.details = null;
        this.timestamp = System.currentTimeMillis();
    }

    public ErrorResponse(int status, String message, String details) {
        this.status = status;
        this.message = message;
        this.details = details;
        this.timestamp = System.currentTimeMillis();
    }

    // Getters
    public int getStatus() {
        return status;
    }

    public String getMessage() {
        return message;
    }

    public String getDetails() {
        return details;
    }

    public long getTimestamp() {
        return timestamp;
    }
}
