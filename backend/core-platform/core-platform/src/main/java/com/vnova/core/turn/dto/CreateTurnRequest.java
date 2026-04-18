package com.vnova.core.turn.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Payload for the POST /v1/turns endpoint representing a conversation turn.
 * 
 * <p>session_id is accepted as a String to allow safe validation in the service layer.
 * Invalid UUID formats will be rejected with a 400 BAD_REQUEST response.</p>
 */
public record CreateTurnRequest(
    
    @NotBlank(message = "session_id cannot be null or blank")
    @JsonProperty("session_id")
    String sessionId,

    @NotNull(message = "input_type cannot be null")
    @JsonProperty("input_type")
    InputType inputType,

    @NotBlank(message = "input_content cannot be empty")
    @JsonProperty("input_content")
    String inputContent,

    @JsonProperty("metadata")
    TurnMetadata metadata
) {}
