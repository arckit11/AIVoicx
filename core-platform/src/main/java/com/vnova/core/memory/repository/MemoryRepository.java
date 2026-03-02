package com.vnova.core.memory.repository;

import com.vnova.core.context.TenantContext;
import com.vnova.core.context.TenantContextHolder;
import com.vnova.core.memory.entity.MemorySnapshotEntity;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

public interface MemoryRepository extends Repository<MemorySnapshotEntity, UUID> {

    Mono<MemorySnapshotEntity> save(MemorySnapshotEntity entity);

    @Query("SELECT * FROM memory_snapshots WHERE id = :id AND tenant_id = :tenantId LIMIT 1")
    Mono<MemorySnapshotEntity> findByIdAndTenantId(UUID id, UUID tenantId);

    @Query("SELECT * FROM memory_snapshots WHERE tenant_id = :tenantId AND session_id = :sessionId ORDER BY created_at DESC LIMIT 1")
    Mono<MemorySnapshotEntity> findTopByTenantIdAndSessionIdOrderByCreatedAtDesc(UUID tenantId, UUID sessionId);

    @Query("SELECT * FROM memory_snapshots WHERE tenant_id = :tenantId")
    Flux<MemorySnapshotEntity> findAllByTenantId(UUID tenantId);

    Mono<Void> deleteByTenantIdAndSessionId(UUID tenantId, UUID sessionId);

    default Flux<MemorySnapshotEntity> findAll() {
        TenantContext context = TenantContextHolder.get();
        String tenantId = context.getTenantId();
        if (tenantId == null || tenantId.isBlank()) {
            throw new IllegalStateException("Tenant id is null or blank");
        }
        return findAllByTenantId(UUID.fromString(tenantId));
    }
}
