package com.vnova.core.turn.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;

/**
 * Payload for the POST /v1/sessions/{sessionId}/interrupt endpoint.
 * 
 * Represents a user barge-in event where the user starts speaking
 * while the system is still generating audio response.
 */
public record InterruptionRequest(
    
    @NotNull(message = "reason cannot be null")
    @JsonProperty("reason")
    String reason

) {}
