package com.vnova.contracts.memory;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Point-in-time snapshot of a session's memory state.
 *
 * <p>
 * Assembled from conversation history, execution context, and session
 * metadata. Passed to the AI reasoning layer so it has full context
 * for generating a response.
 * </p>
 *
 * <p>
 * Pure Java — no Spring, no DB annotations.
 * </p>
 *
 * @param sessionId       the session this snapshot belongs to
 * @param recentTurns     ordered list of recent conversation turns
 * @param contextMetadata key-value context accumulated from executions
 * @param sessionContext  session-level identity and state
 * @param createdAt       when this snapshot was assembled
 */
public record MemorySnapshot(
        String sessionId,
        List<TurnSummary> recentTurns,
        Map<String, Object> contextMetadata,
        SessionContext sessionContext,
        Instant createdAt) {

    /**
     * Summary of a single conversation turn.
     *
     * @param role      the speaker role (e.g. "user", "assistant", "system")
     * @param turnType  classification of the turn (e.g. "message", "summary")
     * @param content   the text content of the turn
     * @param timestamp when this turn occurred
     */
    public record TurnSummary(
            String role,
            String turnType,
            String content,
            Instant timestamp) {
    }

    /**
     * Convenience factory without session context.
     */
    public static MemorySnapshot of(String sessionId,
            List<TurnSummary> recentTurns,
            Map<String, Object> contextMetadata,
            Instant createdAt) {
        return new MemorySnapshot(sessionId, recentTurns, contextMetadata, null, createdAt);
    }

    /**
     * Convenience factory with all fields.
     */
    public static MemorySnapshot of(String sessionId,
            List<TurnSummary> recentTurns,
            Map<String, Object> contextMetadata,
            SessionContext sessionContext,
            Instant createdAt) {
        return new MemorySnapshot(sessionId, recentTurns, contextMetadata, sessionContext, createdAt);
    }
}
