package com.vnova.core.session.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.UUID;

/**
 * Response DTO returned after successfully creating a conversation session.
 *
 * @param sessionId     the unique session identifier
 * @param tenantId      the tenant this session belongs to
 * @param createdAt     ISO-8601 timestamp of session creation
 * @param correlationId the correlation ID for distributed tracing
 * @param status        the session status (always {@code ACTIVE} on creation)
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record CreateSessionResponse(

        @JsonProperty("session_id")
        UUID sessionId,

        @JsonProperty("tenant_id")
        String tenantId,

        @JsonProperty("created_at")
        Instant createdAt,

        @JsonProperty("correlation_id")
        UUID correlationId,

        String status
) {
}
