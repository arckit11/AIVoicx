package com.vnova.core.memory.repository;

import com.vnova.core.memory.entity.SessionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface SessionRepository extends JpaRepository<SessionEntity, String> {

    Optional<SessionEntity> findBySessionId(String sessionId);

    @org.springframework.data.jpa.repository.Query("SELECT s.sessionId FROM SessionEntity s WHERE s.lastActiveAt < :threshold")
    java.util.Collection<String> findExpiredSessionIds(
            @org.springframework.data.repository.query.Param("threshold") java.time.Instant threshold);

    void deleteBySessionId(String sessionId);
}
