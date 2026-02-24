package com.vnova.core.memory.repository;

import com.vnova.core.memory.entity.MemorySnapshotEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface MemoryRepository extends JpaRepository<MemorySnapshotEntity, String> {

    Optional<MemorySnapshotEntity> findTopBySessionIdOrderByCreatedAtDesc(String sessionId);

    MemorySnapshotEntity save(MemorySnapshotEntity entity);

    void deleteBySessionId(String sessionId);
}
