package com.vnova.contracts.memory;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record MemorySnapshot(
        String sessionId,
        List<TurnSummary> recentTurns,
        Map<String, Object> contextMetadata,
        Map<String, Object> memoryMetadata,
        Instant snapshotTimestamp,
        SessionContext sessionContext
) {
    public MemorySnapshot {
        if (recentTurns == null) {
            recentTurns = List.of();
        }
        if (contextMetadata == null) {
            contextMetadata = Map.of();
        }
        if (memoryMetadata == null) {
            memoryMetadata = Map.of();
        }
        if (snapshotTimestamp == null) {
            snapshotTimestamp = Instant.now();
        }
    }

    public static MemorySnapshot of(
            String sessionId,
            List<TurnSummary> recentTurns,
            Map<String, Object> contextMetadata,
            Instant snapshotTimestamp
    ) {
        return new MemorySnapshot(sessionId, recentTurns, contextMetadata, Map.of(), snapshotTimestamp, null);
    }

    public record TurnSummary(
            String role,
            String type,
            String content,
            Instant timestamp
    ) {
    }
}

