package com.vnova.core.memory.record.repository;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Storage representation for encrypted memory records.
 */
public record StoredMemoryRecord(
        UUID id,
        String namespace,
        String service,
        String agent,
        String session,
        String user,
        String key,
        String encryptedValue,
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

    public StoredMemoryRecord {
        metadata = metadata == null ? Map.of() : Map.copyOf(metadata);
    }
}
