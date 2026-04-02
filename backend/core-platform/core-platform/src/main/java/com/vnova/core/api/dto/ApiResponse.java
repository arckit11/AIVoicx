package com.vnova.core.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.UUID;

/**
 * Reusable generic API wrapper for enforcing consistent JSON structures
 * across all endpoints without hardcoded logic.
 *
 * @param <T> the type of the 'data' payload
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiResponse<T> {

    @JsonProperty("correlation_id")
    private UUID correlationId;

    @JsonProperty("status")
    private ResponseStatus status;

    @JsonProperty("data")
    private T data;

    @JsonProperty("error")
    private ErrorResponse error;

    @JsonProperty("timestamp")
    private Instant timestamp;

    public ApiResponse() {
    }

    private ApiResponse(UUID correlationId, ResponseStatus status, T data, ErrorResponse error) {
        this.correlationId = correlationId;
        this.status = status;
        this.data = data;
        this.error = error;
        this.timestamp = Instant.now();
    }

    /**
     * Helper to fluently emit a successful JSON response envelope.
     */
    public static <T> ApiResponse<T> success(T data, UUID correlationId) {
        return new ApiResponse<>(correlationId, ResponseStatus.SUCCESS, data, null);
    }

    /**
     * Helper to fluently emit a structured error response envelope.
     */
    public static <T> ApiResponse<T> error(ErrorResponse errorResponse, UUID correlationId) {
        return new ApiResponse<>(correlationId, ResponseStatus.ERROR, null, errorResponse);
    }

    // Getters and Setters
    public UUID getCorrelationId() { return correlationId; }
    public void setCorrelationId(UUID correlationId) { this.correlationId = correlationId; }

    public ResponseStatus getStatus() { return status; }
    public void setStatus(ResponseStatus status) { this.status = status; }

    public T getData() { return data; }
    public void setData(T data) { this.data = data; }

    public ErrorResponse getError() { return error; }
    public void setError(ErrorResponse error) { this.error = error; }

    public Instant getTimestamp() { return timestamp; }
    public void setTimestamp(Instant timestamp) { this.timestamp = timestamp; }
}
