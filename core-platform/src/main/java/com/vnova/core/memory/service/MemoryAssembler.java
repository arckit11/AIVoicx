package com.vnova.core.memory.service;

import com.vnova.contracts.memory.MemorySnapshot;
import com.vnova.core.memory.entity.ConversationTurnEntity;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Assembles a MemorySnapshot from raw conversation turn entities.
 */
@Component
public class MemoryAssembler {

    public MemorySnapshot assemble(String sessionId, List<ConversationTurnEntity> turns) {
        List<MemorySnapshot.TurnSummary> summaries = turns.stream()
                .map(t -> new MemorySnapshot.TurnSummary(
                        t.getRole(),
                        t.getContent(),
                        t.getCreatedAt()))
                .toList();

        return new MemorySnapshot(sessionId, summaries, Map.of(), null);
    }
}
