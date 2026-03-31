package com.vnova.core.logging;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AuditEventRepository extends JpaRepository<AuditEvent, String> {

    List<AuditEvent> findByExecutionIdOrderByTimestampAsc(String executionId);

    List<AuditEvent> findBySessionId(String sessionId);

    List<AuditEvent> findByAgentId(String agentId);
}