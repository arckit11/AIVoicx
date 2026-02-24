package com.vnova.core.memory.repository;

import com.vnova.core.memory.entity.ConversationTurnEntity;

import java.util.List;

/**
 * Repository interface for conversation turns.
 * Will be backed by R2DBC when reactive DB support is introduced.
 */
public interface ConversationRepository {

    List<ConversationTurnEntity> findBySessionIdOrderByCreatedAtAsc(String sessionId);

    ConversationTurnEntity save(ConversationTurnEntity entity);

    void deleteBySessionId(String sessionId);
}
