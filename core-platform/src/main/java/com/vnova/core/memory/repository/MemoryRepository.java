package com.vnova.core.memory.repository;

import com.vnova.core.context.TenantContext;
import com.vnova.core.context.TenantContextHolder;
import com.vnova.core.memory.entity.MemorySnapshotEntity;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Repository
public interface MemoryRepository extends R2dbcRepository<MemorySnapshotEntity, String> {

    @Query("SELECT * FROM memory_snapshots WHERE tenant_id = :tenantId AND session_id = :sessionId ORDER BY created_at DESC LIMIT 1")
    Mono<MemorySnapshotEntity> findTopByTenantIdAndSessionIdOrderByCreatedAtDesc(String tenantId, String sessionId);

    @Query("SELECT * FROM memory_snapshots WHERE tenant_id = :tenantId")
    Flux<MemorySnapshotEntity> findAllByTenantId(String tenantId);

    Mono<Void> deleteByTenantIdAndSessionId(String tenantId, String sessionId);

    @Override
    default Flux<MemorySnapshotEntity> findAll() {
        TenantContext context = TenantContextHolder.get();
        String tenantId = context.getTenantId();
        if (tenantId == null || tenantId.isBlank()) {
            throw new IllegalStateException("Tenant id is null or blank");
        }
        return findAllByTenantId(tenantId);
    }
}
