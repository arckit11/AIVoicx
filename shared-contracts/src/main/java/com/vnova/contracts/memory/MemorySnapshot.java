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
        Map<String, Object> userMetadata,
        Instant snapshotTimestamp,
        SessionContext sessionContext) {

    /**
     * Compact constructor — provides sensible defaults.
     */
    public MemorySnapshot {
        if (recentTurns == null) {
            recentTurns = List.of();
        }
        if (contextMetadata == null) {
            contextMetadata = Map.of();
        }
        if (userMetadata == null) {
            userMetadata = Map.of();
        }
        if (snapshotTimestamp == null) {
            snapshotTimestamp = Instant.now();
        }
        // sessionContext may be null — callers can populate it when available
    }

    /**
     * Backward-compatible factory — creates a snapshot without SessionContext.
     * Use this to avoid breaking callers that don't yet provide context.
     */
    public static MemorySnapshot of(String sessionId,
            List<TurnSummary> recentTurns,
            Map<String, Object> contextMetadata,
            Instant snapshotTimestamp) {
        return new MemorySnapshot(sessionId, recentTurns, contextMetadata, Map.of(), snapshotTimestamp, null);
    }

    /**
     * A summarized representation of a single conversation turn.
     */
    public record TurnSummary(
            String role,
            String type,
            String content,
            Instant timestamp) {
    }
}
