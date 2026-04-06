package com.vnova.core.memory.record.api;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.Map;

/**
 * Request payload for PUT /memory/{namespace}/{key}.
 */
public record UpdateMemoryRecordRequest(
        @NotNull(message = "expectedVersion is required") @Min(value = 1, message = "expectedVersion must be >= 1") Long expectedVersion,
        @NotNull(message = "value is required") JsonNode value,
        Integer ttlSeconds,
        Map<String, String> metadata,
        String updatedBy,
        String idempotencyKey) {

    public String key() {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'key'");
    }
}
