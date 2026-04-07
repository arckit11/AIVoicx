package com.vnova.core.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;

/**
 * Data Transfer Object for system readiness status.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ReadinessResponse(
        String status,
        String version,
        Instant timestamp,
        String bootId,
        String reason) {
    public static final String READY = "READY";
    public static final String NOT_READY = "NOT_READY";
}
