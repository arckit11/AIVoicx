package com.vnova.core.memory.repository;

import com.vnova.core.memory.entity.ConversationTurnEntity;

import org.springframework.data.repository.query.ReactiveQueryByExampleExecutor;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.data.repository.reactive.ReactiveSortingRepository;
import org.springframework.stereotype.Repository;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

@Repository
/**
 * Reactive repository for conversation turn entities.
 *
 * <p>
 * Extends Spring Data's reactive repository interfaces so that
 * implementations can be backed by R2DBC, an in-memory store, or
 * any other reactive data source.
 * </p>
 */
public interface ConversationRepository
        extends ReactiveCrudRepository<ConversationTurnEntity, UUID>,
        ReactiveSortingRepository<ConversationTurnEntity, UUID>,
        ReactiveQueryByExampleExecutor<ConversationTurnEntity> {

    /**
     * Finds all turns for a given tenant and session, ordered by creation time
     * ascending.
     */
    Flux<ConversationTurnEntity> findByTenantIdAndSessionIdOrderByCreatedAtAsc(UUID tenantId, UUID sessionId);

    /**
     * Deletes all turns for a given tenant and session.
     */
    Mono<Void> deleteByTenantIdAndSessionId(UUID tenantId, UUID sessionId);
}
