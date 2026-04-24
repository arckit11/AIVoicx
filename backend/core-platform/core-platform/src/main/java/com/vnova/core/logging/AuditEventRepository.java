package com.vnova.core.logging;

import reactor.core.publisher.Flux;

import org.springframework.data.r2dbc.repository.R2dbcRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AuditEventRepository extends R2dbcRepository<AuditEvent, String> {

    Flux<AuditEvent> findByExecutionIdOrderByTimestampAsc(String executionId);

    Flux<AuditEvent> findBySessionIdOrderByTimestampAsc(String sessionId);

    Flux<AuditEvent> findByAgentIdOrderByTimestampAsc(String agentId);

    reactor.core.publisher.Mono<Void> deleteByTimestampBefore(java.time.Instant cutoff);
}
