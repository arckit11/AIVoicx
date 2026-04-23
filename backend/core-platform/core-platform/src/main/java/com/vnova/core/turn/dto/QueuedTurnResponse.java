package com.vnova.core.turn.dto;

import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Immediate response payload for async turn queueing.
 */
public record QueuedTurnResponse(
        @JsonProperty("turn_id")
        UUID turnId,

        @JsonProperty("status")
        String status
) {
}
