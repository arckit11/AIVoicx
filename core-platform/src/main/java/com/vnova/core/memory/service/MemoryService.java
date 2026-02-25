package com.vnova.core.memory.service;

import com.vnova.contracts.memory.MemorySnapshot;
import reactor.core.publisher.Mono;

import java.util.Map;

/**
 * Interface for reactive memory orchestration.
 */
public interface MemoryService {

    /**
     * Loads a coherent memory snapshot for the given session.
     */
    Mono<MemorySnapshot> loadSnapshot(String sessionId);

    /**
     * Saves a new conversation turn.
     */
    Mono<Void> saveTurn(String sessionId, String userMessage, String assistantMessage);

    /**
     * Save a turn with tenant context propagation.
     */
    Mono<Void> saveTurn(String sessionId, String userMessage, String assistantMessage, String tenantId);

    /**
     * Merge execution result data into the session's persisted context.
     * Keys in contextUpdates overwrite existing keys; other keys are preserved.
     */
    Mono<Void> updateContext(String sessionId, Map<String, Object> contextUpdates);

    /**
     * Clear all persisted context for the given session.
     * Historical conversation turns are preserved.
     */
    Mono<Void> clearContext(String sessionId);

    /**
     * Completely purges all data related to a session.
     */
    Mono<Void> purgeSession(String sessionId);
}
