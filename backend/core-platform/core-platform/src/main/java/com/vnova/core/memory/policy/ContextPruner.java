package com.vnova.core.memory.policy;

import com.vnova.contracts.memory.MemorySnapshot;
import reactor.core.publisher.Mono;

/**
 * Interface for triggering context summarization or pruning
 * when a conversation exceeds token thresholds.
 */
public interface ContextPruner {

    /**
     * Executes the pruning or summarization sequence proactively.
     * 
     * @param sessionId     the session identifier
     * @param snapshot      the memory context before pruning
     * @param tokensToPrune the estimated tokens necessary to remove or summarize
     * @return a Mono completing when the context pruning has finalized.
     */
    Mono<Void> prune(String sessionId, MemorySnapshot snapshot, int tokensToPrune);
}
