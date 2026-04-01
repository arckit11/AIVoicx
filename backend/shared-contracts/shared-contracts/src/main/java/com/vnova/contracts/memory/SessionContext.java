package com.vnova.contracts.memory;

import java.time.Instant;
import java.util.Map;

/**
 * Shared context definition for a session.
 * Acts as the "ID card" that accompanies every MemorySnapshot,
 * so all modules (core, AI, execution) know who/what the session is.
 *
 * <p>Pure Java — no Spring, no DB annotations.</p>
 */
public record SessionContext(
        String sessionId,
        String userId,
        String tenantId,
        Instant sessionStartedAt,
        int turnCount,
        Map<String, Object> attributes) {

    /**
     * Compact constructor — provides sensible defaults.
     */
    public SessionContext {
        if (sessionStartedAt == null) {
            sessionStartedAt = Instant.now();
        }
        if (attributes == null) {
            attributes = Map.of();
        }
    }

    /**
     * Convenience factory for the minimal case (no extra attributes).
     */
    public static SessionContext of(String sessionId, String userId, String tenantId,
                                     Instant sessionStartedAt, int turnCount) {
        return new SessionContext(sessionId, userId, tenantId, sessionStartedAt, turnCount, Map.of());
    }
}
