package com.vnova.core.memory.strategy;

import com.vnova.contracts.memory.MemorySnapshot;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Sliding window strategy — keeps the most recent N turns.
 */
@Component
public class SlidingWindowStrategy implements ContextTruncationStrategy {

    @Override
    public MemorySnapshot truncate(MemorySnapshot snapshot, int maxTurns) {
        List<MemorySnapshot.TurnSummary> turns = snapshot.recentTurns();
        if (turns.size() <= maxTurns) {
            return snapshot;
        }

        List<MemorySnapshot.TurnSummary> trimmed = turns.subList(
                turns.size() - maxTurns, turns.size());

        return new MemorySnapshot(
                snapshot.sessionId(),
                trimmed,
                snapshot.contextMetadata(),
                snapshot.userMetadata(),
                snapshot.snapshotTimestamp(),
                snapshot.sessionContext());
    }
}
