package com.vnova.core.api.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Standardized error payload containing a specific code and generic message.
 */
public record ErrorResponse(
    @JsonProperty("code")
    String code,

    @JsonProperty("message")
    String message
) {}
