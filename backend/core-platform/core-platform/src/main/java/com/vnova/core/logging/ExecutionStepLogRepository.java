package com.vnova.core.logging;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ExecutionStepLogRepository extends JpaRepository<ExecutionStepLog, String> {

    List<ExecutionStepLog> findByExecutionIdOrderByStepNumberAsc(String executionId);
}