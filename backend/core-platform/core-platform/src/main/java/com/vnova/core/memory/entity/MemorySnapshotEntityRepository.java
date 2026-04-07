package com.vnova.core.memory.entity;

import org.springframework.data.r2dbc.repository.R2dbcRepository;
import java.util.Optional;
import java.util.List;
import java.util.UUID;

public interface MemorySnapshotEntityRepository extends R2dbcRepository<MemorySnapshotEntity, UUID> {
    List<MemorySnapshotEntity> findByTenantId(UUID tenantId);
}
