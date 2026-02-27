package com.vnova.core.memory.repository;

import com.vnova.core.memory.entity.MemorySnapshotEntity;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Reactive in-memory implementation for testing.
 */
public class InMemoryMemoryRepository implements MemoryRepository {

    private final List<MemorySnapshotEntity> store = new ArrayList<>();

    @Override
    public Mono<MemorySnapshotEntity> save(MemorySnapshotEntity entity) {
        if (entity.getSnapshotId() == null || entity.getSnapshotId().isBlank()) {
            entity.setSnapshotId(UUID.randomUUID().toString());
        }
        if (entity.getCreatedAt() == null) {
            entity.setCreatedAt(Instant.now());
        }
        store.add(entity);
        return Mono.just(entity);
    }

    @Override
    public Mono<MemorySnapshotEntity> findByIdAndTenantId(String id, String tenantId) {
        return Mono.justOrEmpty(store.stream()
                .filter(snapshot -> id != null && id.equals(snapshot.getSnapshotId()))
                .filter(snapshot -> tenantId != null && tenantId.equals(snapshot.getTenantId()))
                .findFirst());
    }

    @Override
    public Mono<MemorySnapshotEntity> findTopByTenantIdAndSessionIdOrderByCreatedAtDesc(String tenantId,
            String sessionId) {
        return Mono.justOrEmpty(store.stream()
                .filter(snapshot -> tenantId != null && tenantId.equals(snapshot.getTenantId()))
                .filter(snapshot -> sessionId != null && sessionId.equals(snapshot.getSessionId()))
                .sorted(Comparator.comparing(
                        MemorySnapshotEntity::getCreatedAt,
                        Comparator.nullsLast(Comparator.naturalOrder())).reversed())
                .findFirst());
    }

    @Override
    public Flux<MemorySnapshotEntity> findAllByTenantId(String tenantId) {
        return Flux.fromIterable(store)
                .filter(snapshot -> tenantId != null && tenantId.equals(snapshot.getTenantId()));
    }

    @Override
    public Mono<Void> deleteByTenantIdAndSessionId(String tenantId, String sessionId) {
        store.removeIf(snapshot -> tenantId != null
                && tenantId.equals(snapshot.getTenantId())
                && sessionId != null
                && sessionId.equals(snapshot.getSessionId()));
        return Mono.empty();
    }

    // Compatibility helpers used by older test fixtures.
    public Mono<MemorySnapshotEntity> findTopBySessionIdOrderByCreatedAtDesc(String sessionId) {
        return Mono.justOrEmpty(store.stream()
                .filter(snapshot -> sessionId != null && sessionId.equals(snapshot.getSessionId()))
                .sorted(Comparator.comparing(
                        MemorySnapshotEntity::getCreatedAt,
                        Comparator.nullsLast(Comparator.naturalOrder())).reversed())
                .findFirst());
    }

    public Mono<Void> deleteBySessionId(String sessionId) {
        store.removeIf(snapshot -> sessionId != null && sessionId.equals(snapshot.getSessionId()));
        return Mono.empty();
    }
}
