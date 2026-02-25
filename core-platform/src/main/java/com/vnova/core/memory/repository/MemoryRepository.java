package com.vnova.core.memory.repository;

import com.vnova.core.memory.entity.MemorySnapshotEntity;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

@Repository
public interface MemoryRepository extends R2dbcRepository<MemorySnapshotEntity, String> {

    @Query("SELECT * FROM memory_snapshots WHERE session_id = :sessionId ORDER BY created_at DESC LIMIT 1")
    Mono<MemorySnapshotEntity> findTopBySessionIdOrderByCreatedAtDesc(String sessionId);

    Mono<Void> deleteBySessionId(String sessionId);
}
