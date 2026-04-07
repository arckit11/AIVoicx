package com.vnova.core.memory.record.api;

import java.util.List;

/**
 * Paginated query response for GET /memory.
 */
public record MemoryRecordQueryResponse(
        List<MemoryRecordResponse> items,
        int page,
        int size,
        long total) {
}
