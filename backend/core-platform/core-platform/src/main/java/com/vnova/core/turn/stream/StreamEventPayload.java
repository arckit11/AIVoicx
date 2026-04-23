package com.vnova.core.turn.stream;

import java.time.Instant;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Payload sent via Server-Sent Events for turn processing updates.
 */
public record StreamEventPayload(
    @JsonProperty("turn_id")
    String turnId,

    @JsonProperty("event_type")
    String eventType,

    @JsonProperty("message")
    String message,

    @JsonProperty("data")
    Object data,

    @JsonProperty("timestamp")
    Instant timestamp
) {
    public StreamEventPayload(String turnId, StreamEventType eventType, String message, Object data) {
        this(
            turnId,
            eventType.name(),
            message,
            data,
            Instant.now()
        );
    }

    public StreamEventPayload(String turnId, StreamEventType eventType, String message) {
        this(turnId, eventType, message, null);
    }
}
