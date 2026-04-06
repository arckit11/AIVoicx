package com.vnova.core.logging;

import org.springframework.data.r2dbc.repository.R2dbcRepository;
import org.springframework.stereotype.Repository;

import reactor.core.publisher.Flux;

@Repository
public interface ExecutionStepLogRepository extends R2dbcRepository<ExecutionStepLog, String> {

    Flux<ExecutionStepLog> findByExecutionIdOrderByStepNumberAsc(String executionId);
}
