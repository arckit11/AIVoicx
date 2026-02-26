package com.vnova.core.memory.repository;

<<<<<<< HEAD
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import org.springframework.stereotype.Repository;

import com.vnova.core.memory.entity.ConversationTurnEntity;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
=======
import com.vnova.core.memory.entity.ConversationTurnEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
>>>>>>> origin/main

@Repository
public interface ConversationRepository extends R2dbcRepository<ConversationTurnEntity, String> {

    Flux<ConversationTurnEntity> findBySessionIdOrderByCreatedAtAsc(String sessionId);

<<<<<<< HEAD
    Mono<Void> deleteBySessionId(String sessionId);
=======
    List<ConversationTurnEntity> findBySessionIdOrderByTurnNumberAsc(String sessionId);

    @Query("SELECT MAX(c.turnNumber) FROM ConversationTurnEntity c WHERE c.sessionId = :sessionId")
    Optional<Integer> findMaxTurnNumberBySessionId(String sessionId);

    void deleteBySessionId(String sessionId);
>>>>>>> origin/main
}
