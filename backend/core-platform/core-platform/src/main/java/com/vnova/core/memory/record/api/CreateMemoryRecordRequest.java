package com.vnova.core.memory.record.api;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.Map;

/**
 * Request payload for POST /memory.
 */
public record CreateMemoryRecordRequest(
        String namespace,
        String service,
        String agent,
        String session,
        String user,
        @NotBlank(message = "key is required") String key,
        @NotNull(message = "value is required") JsonNode value,
        Integer ttlSeconds,
        Map<String, String> metadata,
        String createdBy,
        String idempotencyKey) {
}
