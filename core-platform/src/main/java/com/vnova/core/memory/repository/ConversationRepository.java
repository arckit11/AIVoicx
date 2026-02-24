package com.vnova.core.memory.repository;

import com.vnova.core.memory.entity.ConversationTurnEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ConversationRepository extends JpaRepository<ConversationTurnEntity, String> {

    List<ConversationTurnEntity> findBySessionIdOrderByCreatedAtAsc(String sessionId);

    List<ConversationTurnEntity> findBySessionIdOrderByCreatedAtAsc(String sessionId);

    void deleteBySessionId(String sessionId);
}
