package com.vnova.core.memory.record.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.JsonNode;
import com.vnova.core.memory.record.model.MemoryRecord;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * External API response model for memory records.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record MemoryRecordResponse(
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
        boolean deleted) {

    public static MemoryRecordResponse from(MemoryRecord record) {
        return new MemoryRecordResponse(
                record.id(),
                record.namespace(),
                record.service(),
                record.agent(),
                record.session(),
                record.user(),
                record.key(),
                record.value(),
                record.version(),
                record.createdAt(),
                record.updatedAt(),
                record.ttlSeconds(),
                record.expiresAt(),
                record.metadata(),
                record.createdBy(),
                record.checksum(),
                record.deleted());
    }
}
