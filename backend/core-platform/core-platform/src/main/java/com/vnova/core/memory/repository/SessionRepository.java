package com.vnova.core.memory.repository;

import java.time.Instant;
import java.util.UUID;

import org.springframework.data.repository.query.ReactiveQueryByExampleExecutor;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.data.repository.reactive.ReactiveSortingRepository;
import org.springframework.stereotype.Repository;

import com.vnova.core.memory.entity.SessionEntity;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Repository
/**
 * Reactive repository for session entities.
 */
public interface SessionRepository
        extends ReactiveCrudRepository<SessionEntity, UUID>,
        ReactiveSortingRepository<SessionEntity, UUID>,
        ReactiveQueryByExampleExecutor<SessionEntity> {

    Mono<SessionEntity> findByTenantIdAndId(UUID tenantId, UUID id);

    Mono<Void> deleteByTenantIdAndId(UUID tenantId, UUID id);

    /**
     * Finds sessions belonging to a tenant that have been inactive since before the threshold.
     */
    Flux<SessionEntity> findAllByTenantIdAndLastActiveAtBefore(UUID tenantId, Instant threshold);

    /**
     * Finds all sessions across all tenants that have been inactive since before the threshold.
     */
    Flux<SessionEntity> findAllByLastActiveAtBefore(Instant threshold);
}
