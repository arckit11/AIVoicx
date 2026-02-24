package com.vnova.core.memory.repository;

import com.vnova.core.memory.entity.MemorySnapshotEntity;

import java.util.Optional;

/**
 * Repository interface for memory snapshots.
 * Will be backed by R2DBC when reactive DB support is introduced.
 */
public interface MemoryRepository {

    Optional<MemorySnapshotEntity> findTopBySessionIdOrderByCreatedAtDesc(String sessionId);

    MemorySnapshotEntity save(MemorySnapshotEntity entity);

    void deleteBySessionId(String sessionId);
}
