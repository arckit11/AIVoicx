package com.vnova.core.memory.service;

import com.vnova.contracts.memory.MemorySnapshot;

import reactor.core.publisher.Mono;

/**
 * Core memory service interface for loading snapshots and managing session
 * data.
 */
public interface MemoryService {

    /**
     * Loads a point-in-time memory snapshot for the given session.
     */
    Mono<MemorySnapshot> loadSnapshot(String sessionId);

    /**
     * Purges all memory data associated with the given session.
     */
    Mono<Void> purgeSession(String sessionId);

    /**
     * Explicitly appends a memory turn into the active storage for a session.
     */
    Mono<Void> appendTurn(String sessionId, com.vnova.core.memory.dto.AppendTurnRequest request);
}
