package com.vnova.core.memory.service;

import com.vnova.contracts.memory.MemorySnapshot;

import java.util.Map;

/**
 * Interface for memory orchestration.
 */
public interface MemoryService {

    MemorySnapshot loadSnapshot(String sessionId);

    void saveTurn(String sessionId, String userMessage, String assistantMessage);

    /**
     * Save a turn with tenant context propagation.
     * The tenantId is set on the session during upsert.
     */
    default void saveTurn(String sessionId, String userMessage, String assistantMessage, String tenantId) {
        saveTurn(sessionId, userMessage, assistantMessage);
    }

    /**
     * Merge execution result data into the session's persisted context.
     * Keys in contextUpdates overwrite existing keys; other keys are preserved.
     * If a value is null, the corresponding key is removed from the context.
     */
    default void updateContext(String sessionId, Map<String, Object> contextUpdates) {
        // default no-op for backward compatibility
    }

    /**
     * Clear all persisted context for the given session.
     * Historical conversation turns are preserved; only the metadata context is
     * purged.
     */
    default void clearContext(String sessionId) {
        // default no-op
    }

    /**
     * Merge updates into the persistent user-level memory context.
     * Overwrites existing keys; null values remove keys.
     */
    void updateUserMemory(String userId, Map<String, Object> contextUpdates);

    /**
     * Completely purges all long-term user-level memory for the given user.
     */
    void clearUserMemory(String userId);

    /**
     * Completely purges all data related to a session (session metadata, snapshots,
     * and conversation history).
     * Used for automatic cleanup of expired sessions.
     */
    void purgeSession(String sessionId);
}
