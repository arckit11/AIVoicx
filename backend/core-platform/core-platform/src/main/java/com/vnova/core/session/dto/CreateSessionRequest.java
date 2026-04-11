package com.vnova.core.session.dto;

import java.util.Map;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * Request DTO for creating a new conversation session.
 *
 * <p>Validated at the controller layer via Jakarta Bean Validation.
 * The {@code tenantId} is cross-checked against the JWT-authenticated tenant
 * to enforce multi-tenant isolation.</p>
 *
 * @param tenantId  the tenant's UUID (must match authenticated tenant)
 * @param userId    the user identifier within the tenant
 * @param channel   the channel type — must be {@code "voice"} or {@code "text"}
 * @param metadata  arbitrary metadata to associate with the session
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record CreateSessionRequest(

        @NotBlank(message = "tenant_id must not be null or blank")
        @JsonProperty("tenant_id")
        String tenantId,

        @NotBlank(message = "user_id must not be null or blank")
        @JsonProperty("user_id")
        String userId,

        @NotNull(message = "channel must not be null")
        @Pattern(regexp = "^(voice|text)$", message = "channel must be 'voice' or 'text'")
        @JsonProperty("channel")
        String channel,

        @JsonProperty("metadata")
        Map<String, Object> metadata
) {
}
