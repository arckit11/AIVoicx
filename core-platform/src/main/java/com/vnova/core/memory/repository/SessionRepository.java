package com.vnova.core.memory.repository;

import com.vnova.core.memory.entity.SessionEntity;

/**
 * Repository interface for sessions.
 * Will be backed by R2DBC when reactive DB support is introduced.
 */
public interface SessionRepository {

    SessionEntity save(SessionEntity entity);
}
