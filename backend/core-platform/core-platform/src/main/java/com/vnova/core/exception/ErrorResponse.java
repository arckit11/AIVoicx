package com.vnova.core.exception;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;

/**
 * Standardized API error response payload envelope.
 * Always returned with an HTTP status code mapping to the failure.
 */
public record ErrorResponse(
        @JsonProperty("status") String status,
        @JsonProperty("error") ErrorDetails error
) {

    /**
     * Helper to quickly build an error response body.
     */
    public static ErrorResponse build(String errorCode, String message, String correlationId) {
        return new ErrorResponse(
                "ERROR",
                new ErrorDetails(
                        errorCode,
                        message,
                        correlationId != null ? correlationId : "UNKNOWN",
                        Instant.now().toString()
                )
        );
    }

    public record ErrorDetails(
            @JsonProperty("errorCode") String errorCode,
            @JsonProperty("message") String message,
            @JsonProperty("correlationId") String correlationId,
            @JsonProperty("timestamp") String timestamp
    ) {}
}
