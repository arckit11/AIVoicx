package com.vnova.core.session.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.UUID;

/**
 * Response DTO when closing a conversation session.
 * 
 * @param sessionId the session identifier
 * @param status the session status (CLOSED)
 * @param closedAt timestamp of when the session was closed
 * @param reason the reason for closing the session
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record CloseSessionResponse(

        @JsonProperty("session_id")
        UUID sessionId,

        String status,

        @JsonProperty("closed_at")
        Instant closedAt,

        String reason
) {
}
