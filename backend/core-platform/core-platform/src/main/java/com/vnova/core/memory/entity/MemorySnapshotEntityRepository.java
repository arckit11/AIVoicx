package com.vnova.core.memory.entity;

import org.springframework.data.r2dbc.repository.R2dbcRepository;
import java.util.Optional;
import java.util.List;

public interface MemorySnapshotEntityRepository extends R2dbcRepository<MemorySnapshotEntity, String> {
    List<MemorySnapshotEntity> findByTenantId(String tenantId);
    Optional<MemorySnapshotEntity> findBySnapshotId(String snapshotId);
}
