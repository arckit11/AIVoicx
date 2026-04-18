package com.vnova.core.turn.dto;

import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Clean data payload returned representing a successful Turn ingestion.
 */
public record TurnResponse(
    @JsonProperty("turn_id")
    UUID turnId,

    @JsonProperty("session_id")
    UUID sessionId,

    @JsonProperty("tenant_id")
    UUID tenantId,

    @JsonProperty("processing_state")
    ProcessingState processingState,

    @JsonProperty("message")
    String message
) {}
