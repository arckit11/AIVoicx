package com.vnova.core.memory.repository;

import com.vnova.core.memory.entity.ConversationTurnEntity;
import org.springframework.stereotype.Repository;

import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * In-memory implementation of ConversationRepository.
 * Placeholder until R2DBC reactive repository is introduced.
 * 
 * Hardened for concurrency using ConcurrentHashMap grouped by sessionId
 * to ensure isolation and performance during parallel access.
 */
@Repository
public class InMemoryConversationRepository implements ConversationRepository {

    private final Map<String, List<ConversationTurnEntity>> store = new ConcurrentHashMap<>();

    @Override
    public List<ConversationTurnEntity> findBySessionIdOrderByCreatedAtAsc(String sessionId) {
        List<ConversationTurnEntity> sessionTurns = store.get(sessionId);
        if (sessionTurns == null) {
            return Collections.emptyList();
        }
        return sessionTurns.stream()
                .sorted(Comparator.comparing(ConversationTurnEntity::getCreatedAt))
                .toList();
    }

    @Override
    public ConversationTurnEntity save(ConversationTurnEntity entity) {
        if (entity == null || entity.getSessionId() == null) {
            return entity;
        }
        entity.init();
        store.computeIfAbsent(entity.getSessionId(), k -> new CopyOnWriteArrayList<>())
                .add(entity);
        return entity;
    }

    @Override
    public void deleteBySessionId(String sessionId) {
        store.remove(sessionId);
    }
}
