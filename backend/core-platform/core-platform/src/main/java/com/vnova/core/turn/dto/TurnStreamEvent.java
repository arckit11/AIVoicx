package com.vnova.core.turn.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.UUID;

/**
 * Payload representing a streaming update event for a conversation turn.
 */
public record TurnStreamEvent(
    @JsonProperty("turn_id")
    UUID turnId,

    @JsonProperty("session_id")
    UUID sessionId,

    @JsonProperty("state")
    ProcessingState state,

    @JsonProperty("message")
    String message,

    @JsonProperty("timestamp")
    Instant timestamp
) {}
