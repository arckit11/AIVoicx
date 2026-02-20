package com.vnova.contracts.memory;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * A snapshot of conversation memory for AI context building.
 */
public record MemorySnapshot(
        String sessionId,
        List<TurnSummary> recentTurns,
        Map<String, Object> contextMetadata,
        Instant snapshotTimestamp) {
    public MemorySnapshot {
        if (recentTurns == null) {
            recentTurns = List.of();
        }
        if (contextMetadata == null) {
            contextMetadata = Map.of();
        }
        if (snapshotTimestamp == null) {
            snapshotTimestamp = Instant.now();
        }
    }

    /**
     * A summarized representation of a single conversation turn.
     */
    public record TurnSummary(
            String role,
            String content,
            Instant timestamp) {
    }
}
