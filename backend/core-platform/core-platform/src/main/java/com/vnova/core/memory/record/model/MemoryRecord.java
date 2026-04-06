package com.vnova.core.memory.record.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.JsonNode;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Immutable domain model for a versioned memory record.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record MemoryRecord(
        UUID id,
        String namespace,
        String service,
        String agent,
        String session,
        String user,
        String key,
        JsonNode value,
        long version,
        Instant createdAt,
        Instant updatedAt,
        long ttlSeconds,
        Instant expiresAt,
        Map<String, String> metadata,
        String createdBy,
        String checksum,
        boolean deleted,
        String idempotencyKey) {

    public MemoryRecord {
        metadata = metadata == null ? Map.of() : Map.copyOf(metadata);
    }
}
