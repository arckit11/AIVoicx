package com.vnova.core.memory.entity;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.List;

public interface MemorySnapshotEntityRepository extends JpaRepository<MemorySnapshotEntity, String> {
    List<MemorySnapshotEntity> findByTenantId(String tenantId);
    Optional<MemorySnapshotEntity> findBySnapshotId(String snapshotId);
}
