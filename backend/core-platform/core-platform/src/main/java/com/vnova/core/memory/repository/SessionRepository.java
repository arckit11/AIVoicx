package com.vnova.core.memory.repository;

import com.vnova.core.memory.entity.SessionEntity;

import org.springframework.data.repository.query.ReactiveQueryByExampleExecutor;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.data.repository.reactive.ReactiveSortingRepository;
import org.springframework.stereotype.Repository;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

@Repository
/**
 * Reactive repository for session entities.
 */
public interface SessionRepository
        extends ReactiveCrudRepository<SessionEntity, UUID>,
        ReactiveSortingRepository<SessionEntity, UUID>,
        ReactiveQueryByExampleExecutor<SessionEntity> {

    Mono<SessionEntity> findByTenantIdAndSessionId(UUID tenantId, UUID sessionId);

    Mono<Void> deleteByTenantIdAndSessionId(UUID tenantId, UUID sessionId);

    /**
     * Finds session IDs that have been inactive since before the given threshold.
     */
    Flux<UUID> findExpiredSessionIdsByTenantId(UUID tenantId, Instant threshold);
}
