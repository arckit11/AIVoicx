package com.vnova.core.execution.repository;

import java.time.Instant;
import java.util.UUID;

import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import org.springframework.stereotype.Repository;

import com.vnova.core.execution.entity.ExecutionTraceEntity;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * R2DBC repository for ExecutionTrace records.
 * Provides reactive access to execution trace data.
 */
@Repository
public interface ExecutionTraceRepository extends R2dbcRepository<ExecutionTraceEntity, UUID> {

    Mono<ExecutionTraceEntity> findByExecutionId(String executionId);

    Flux<ExecutionTraceEntity> findBySessionId(String sessionId);

    Flux<ExecutionTraceEntity> findBySessionIdOrderByStartedAtDesc(String sessionId);

    Flux<ExecutionTraceEntity> findByTenantIdAndUserIdOrderByStartedAtDesc(UUID tenantId, UUID userId);

    Flux<ExecutionTraceEntity> findByStatus(String status);

    @Query("SELECT * FROM execution_traces WHERE session_id = :sessionId AND status = 'COMPLETED' ORDER BY started_at DESC LIMIT 1")
    Mono<ExecutionTraceEntity> findLatestCompletedTraceBySessionId(String sessionId);

    @Query("SELECT * FROM execution_traces WHERE tenant_id = :tenantId AND status = 'REPLAYED' AND replayed_at BETWEEN :from AND :to ORDER BY replayed_at DESC")
    Flux<ExecutionTraceEntity> findReplayedTraces(UUID tenantId, Instant from, Instant to);
}
