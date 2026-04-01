package com.vnova.core.logging;

import org.springframework.data.r2dbc.repository.R2dbcRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AuditEventRepository extends R2dbcRepository<AuditEvent, String> {

    List<AuditEvent> findByExecutionIdOrderByTimestampAsc(String executionId);

    List<AuditEvent> findBySessionId(String sessionId);

    List<AuditEvent> findByAgentId(String agentId);
}