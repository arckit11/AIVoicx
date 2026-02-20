package com.vnova.core.memory.service;

import com.vnova.contracts.memory.MemorySnapshot;

/**
 * Interface for memory orchestration.
 */
public interface MemoryService {

    MemorySnapshot loadSnapshot(String sessionId);

    void saveTurn(String sessionId, String userMessage, String assistantMessage);
}
