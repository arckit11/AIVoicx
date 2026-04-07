package com.vnova.core.memory.record.model;

/**
 * Query descriptor for memory search APIs.
 */
public record MemoryRecordQuery(
        String tenantId,
        String namespace,
        String agent,
        String session,
        Long version,
        int page,
        int size) {
}
