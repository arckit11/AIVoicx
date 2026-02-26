package com.vnova.core.memory.repository;

import com.vnova.core.memory.entity.ConversationTurnEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ConversationRepository extends JpaRepository<ConversationTurnEntity, String> {

    List<ConversationTurnEntity> findBySessionIdOrderByCreatedAtAsc(String sessionId);

    List<ConversationTurnEntity> findBySessionIdOrderByCreatedAtAscTurnNumberAsc(String sessionId);

    List<ConversationTurnEntity> findBySessionIdOrderByTurnNumberAsc(String sessionId);

    @Query("SELECT MAX(c.turnNumber) FROM ConversationTurnEntity c WHERE c.sessionId = :sessionId")
    Optional<Integer> findMaxTurnNumberBySessionId(String sessionId);

    void deleteBySessionId(String sessionId);
}
