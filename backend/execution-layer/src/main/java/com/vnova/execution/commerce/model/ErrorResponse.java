package com.vnova.execution.commerce.model;

import java.time.Instant;

/**
 * Standardized error response for all commerce operations.
 * 
 * ✓ CONTRACT ENFORCED: All errors follow this consistent format
 * ✓ ERROR CODES: Machine-readable codes for client-side handling
 * ✓ TIMESTAMPS: Every error includes server timestamp for tracing
 * ✓ CORRELATION: Request correlation ID for end-to-end tracing
 * 
 * Example:
 * {
 *   "error_code": "INVALID_PAYMENT_TOKEN",
 *   "error_message": "Payment token format invalid",
 *   "timestamp": "2026-04-07T10:30:45.123Z",
 *   "correlation_id": "req-abc-123-def",
 *   "path": "/api/execution/orders"
 * }
 */
public class ErrorResponse {
    private String error_code;
    private String error_message;
    private Instant timestamp;
    private String correlation_id;
    private String path;

    public ErrorResponse() {
        this.timestamp = Instant.now();
    }

    public ErrorResponse(String error_code, String error_message) {
        this.error_code = error_code;
        this.error_message = error_message;
        this.timestamp = Instant.now();
    }

    public ErrorResponse(String error_code, String error_message, String correlation_id, String path) {
        this.error_code = error_code;
        this.error_message = error_message;
        this.correlation_id = correlation_id;
        this.path = path;
        this.timestamp = Instant.now();
    }

    public static ErrorResponse of(String error_code, String error_message) {
        return new ErrorResponse(error_code, error_message);
    }

    public static ErrorResponse of(String error_code, String error_message, String correlation_id, String path) {
        return new ErrorResponse(error_code, error_message, correlation_id, path);
    }

    // Getters and setters
    public String getError_code() {
        return error_code;
    }

    public void setError_code(String error_code) {
        this.error_code = error_code;
    }

    public String getError_message() {
        return error_message;
    }

    public void setError_message(String error_message) {
        this.error_message = error_message;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Instant timestamp) {
        this.timestamp = timestamp;
    }

    public String getCorrelation_id() {
        return correlation_id;
    }

    public void setCorrelation_id(String correlation_id) {
        this.correlation_id = correlation_id;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }
}
