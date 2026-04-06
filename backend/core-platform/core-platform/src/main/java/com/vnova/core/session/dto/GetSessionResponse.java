package com.vnova.core.session.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Response DTO returned when retrieving a conversation session.
 *
 * @param sessionId     the unique session identifier
 * @param tenantId      the tenant this session belongs to
 * @param userId        the user identifier within the tenant
 * @param channel       the channel type (voice | text)
 * @param status        the session status (ACTIVE | CLOSED)
 * @param metadata      metadata map associated with the session
 * @param correlationId the correlation ID for distributed tracing
 * @param createdAt     ISO-8601 timestamp of session creation
 * @param updatedAt     ISO-8601 timestamp of last session update
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record GetSessionResponse(

        @JsonProperty("session_id")
        UUID sessionId,

        @JsonProperty("tenant_id")
        String tenantId,

        @JsonProperty("user_id")
        String userId,

        String channel,
        String status,
        Map<String, Object> metadata,

        @JsonProperty("correlation_id")
        UUID correlationId,

        @JsonProperty("created_at")
        Instant createdAt,

        @JsonProperty("updated_at")
        Instant updatedAt
) {
}
