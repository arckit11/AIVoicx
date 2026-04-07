package com.vnova.core.memory.repository;

import com.vnova.core.memory.entity.MemorySnapshotEntity;
import org.springframework.data.repository.query.ReactiveQueryByExampleExecutor;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.data.repository.reactive.ReactiveSortingRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Reactive repository for memory snapshot entities.
 * Used for testing isolation and persistence logic.
 */
public interface MemoryRepository
        extends ReactiveCrudRepository<MemorySnapshotEntity, UUID>,
        ReactiveSortingRepository<MemorySnapshotEntity, UUID>,
        ReactiveQueryByExampleExecutor<MemorySnapshotEntity> {

    Mono<MemorySnapshotEntity> findByIdAndTenantId(UUID id, UUID tenantId);

    Flux<MemorySnapshotEntity> findAllByTenantId(UUID tenantId);

    Mono<MemorySnapshotEntity> findTopByTenantIdAndSessionIdOrderByCreatedAtDesc(UUID tenantId, UUID sessionId);

    Mono<Void> deleteByTenantIdAndSessionId(UUID tenantId, UUID sessionId);
}
