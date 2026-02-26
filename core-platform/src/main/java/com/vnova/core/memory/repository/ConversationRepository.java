package com.vnova.core.memory.repository;

import org.springframework.data.r2dbc.repository.R2dbcRepository;
import org.springframework.stereotype.Repository;

import com.vnova.core.memory.entity.ConversationTurnEntity;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Repository
public interface ConversationRepository extends R2dbcRepository<ConversationTurnEntity, String> {

    Flux<ConversationTurnEntity> findBySessionIdOrderByCreatedAtAsc(String sessionId);

    Mono<Void> deleteBySessionId(String sessionId);
}
