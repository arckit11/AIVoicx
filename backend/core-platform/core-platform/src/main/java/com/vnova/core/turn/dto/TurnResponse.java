package com.vnova.core.turn.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.UUID;

/**
 * Clean data payload returned representing a successful Turn ingestion.
 */
public record TurnResponse(
    @JsonProperty("turn_id")
    UUID turnId,

    @JsonProperty("session_id")
    UUID sessionId,

    @JsonProperty("processing_state")
    ProcessingState processingState,

    @JsonProperty("message")
    String message
) {}
