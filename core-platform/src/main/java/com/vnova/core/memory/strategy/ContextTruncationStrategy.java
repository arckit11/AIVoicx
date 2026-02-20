package com.vnova.core.memory.strategy;

import com.vnova.contracts.memory.MemorySnapshot;

/**
 * Strategy interface for trimming conversation context
 * to fit within LLM token limits.
 */
public interface ContextTruncationStrategy {

    /**
     * Truncate the given memory snapshot to fit within the allowed context window.
     */
    MemorySnapshot truncate(MemorySnapshot snapshot, int maxTurns);
}
