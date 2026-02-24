package com.vnova.core.memory.repository;

import com.vnova.core.memory.entity.MemorySnapshotEntity;
import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory implementation of MemoryRepository.
 * Placeholder until R2DBC reactive repository is introduced.
 * 
 * Hardened for concurrency using ConcurrentHashMap to ensure atomic upserts
 * and isolation per sessionId.
 */
@Repository
public class InMemoryMemoryRepository implements MemoryRepository {

    private final Map<String, MemorySnapshotEntity> store = new ConcurrentHashMap<>();

    @Override
    public Optional<MemorySnapshotEntity> findTopBySessionIdOrderByCreatedAtDesc(String sessionId) {
        return Optional.ofNullable(store.get(sessionId));
    }

    @Override
    public MemorySnapshotEntity save(MemorySnapshotEntity entity) {
        if (entity == null || entity.getSessionId() == null) {
            return entity;
        }
        entity.init();
        store.put(entity.getSessionId(), entity);
        return entity;
    }

    @Override
    public void deleteBySessionId(String sessionId) {
        store.remove(sessionId);
    }
}
