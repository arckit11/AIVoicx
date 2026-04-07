package com.vnova.core.memory.policy;

import com.vnova.contracts.memory.MemorySnapshot;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/**
 * Temporary no-op implementation for the ContextPruner interface.
 * Pending future implementation user stories for the summarization flow.
 */
public class NoOpContextPruner implements ContextPruner {

    private static final Logger log = LoggerFactory.getLogger(NoOpContextPruner.class);

    @Override
    public Mono<Void> prune(String sessionId, MemorySnapshot snapshot, int tokensToPrune) {
        log.warn(
                "Session [{}] exceeded safe token margin and requires pruning of {} tokens. Evaluated by NoOpContextPruner - summarization not yet implemented.",
                sessionId, tokensToPrune);
        return Mono.empty();
    }
}
