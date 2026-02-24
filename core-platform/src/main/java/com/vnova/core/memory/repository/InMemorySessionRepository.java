package com.vnova.core.memory.repository;

import com.vnova.core.memory.entity.SessionEntity;
import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory implementation of SessionRepository.
 * Placeholder until R2DBC reactive repository is introduced.
 */
@Repository
public class InMemorySessionRepository implements SessionRepository {

    private final Map<String, SessionEntity> store = new ConcurrentHashMap<>();

    @Override
    public SessionEntity save(SessionEntity entity) {
        entity.init();
        store.put(entity.getSessionId(), entity);
        return entity;
    }

    @Override
    public Optional<SessionEntity> findBySessionId(String sessionId) {
        return Optional.ofNullable(store.get(sessionId));
    }

    @Override
    public java.util.Collection<String> findExpiredSessionIds(java.time.Instant threshold) {
        return store.values().stream()
                .filter(s -> s.getLastActiveAt() != null && s.getLastActiveAt().isBefore(threshold))
                .map(com.vnova.core.memory.entity.SessionEntity::getSessionId)
                .collect(java.util.stream.Collectors.toList());
    }

    @Override
    public void deleteBySessionId(String sessionId) {
        store.remove(sessionId);
    }
}
