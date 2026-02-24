package com.vnova.core.memory.repository;

import com.vnova.core.memory.entity.SessionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface SessionRepository extends JpaRepository<SessionEntity, String> {

    Optional<SessionEntity> findBySessionId(String sessionId);

    java.util.Collection<String> findExpiredSessionIds(java.time.Instant threshold);

    void deleteBySessionId(String sessionId);
}
