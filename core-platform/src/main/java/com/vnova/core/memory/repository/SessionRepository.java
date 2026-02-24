package com.vnova.core.memory.repository;

import com.vnova.core.memory.entity.SessionEntity;

import java.util.Optional;

/**
 * Repository interface for sessions.
 * Will be backed by R2DBC when reactive DB support is introduced.
 */
public interface SessionRepository {

    SessionEntity save(SessionEntity entity);

    Optional<SessionEntity> findBySessionId(String sessionId);

    java.util.Collection<String> findExpiredSessionIds(java.time.Instant threshold);

    void deleteBySessionId(String sessionId);
}
