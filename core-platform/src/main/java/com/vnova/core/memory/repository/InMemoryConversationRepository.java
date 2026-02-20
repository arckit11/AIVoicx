package com.vnova.core.memory.repository;

import com.vnova.core.memory.entity.ConversationTurnEntity;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * In-memory implementation of ConversationRepository.
 * Placeholder until R2DBC reactive repository is introduced.
 */
@Repository
public class InMemoryConversationRepository implements ConversationRepository {

    private final List<ConversationTurnEntity> store = new CopyOnWriteArrayList<>();

    @Override
    public List<ConversationTurnEntity> findBySessionIdOrderByCreatedAtAsc(String sessionId) {
        return store.stream()
                .filter(t -> sessionId.equals(t.getSessionId()))
                .sorted(Comparator.comparing(ConversationTurnEntity::getCreatedAt))
                .toList();
    }

    @Override
    public ConversationTurnEntity save(ConversationTurnEntity entity) {
        entity.init();
        store.add(entity);
        return entity;
    }
}
