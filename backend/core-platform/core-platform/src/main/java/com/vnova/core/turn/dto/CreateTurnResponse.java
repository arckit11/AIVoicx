package com.vnova.core.turn.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Standard response payload indicating receipt of a turn.
 */
public record CreateTurnResponse(
    
    @JsonProperty("turn_id")
    UUID turnId,

    @JsonProperty("session_id")
    UUID sessionId,

    @JsonProperty("correlation_id")
    UUID correlationId,

    @JsonProperty("status")
    String status,

    @JsonProperty("timestamp")
    OffsetDateTime timestamp
) {}
