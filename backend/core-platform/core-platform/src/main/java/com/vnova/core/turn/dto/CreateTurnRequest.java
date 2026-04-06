package com.vnova.core.turn.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/**
 * Payload for the POST /v1/turns endpoint representing a conversation turn.
 */
public record CreateTurnRequest(
    
    @NotNull(message = "session_id cannot be null")
    @JsonProperty("session_id")
    UUID sessionId,

    @NotNull(message = "input_type cannot be null")
    @JsonProperty("input_type")
    InputType inputType,

    @NotBlank(message = "input_content cannot be empty")
    @JsonProperty("input_content")
    String inputContent,

    @JsonProperty("metadata")
    TurnMetadata metadata
) {}
