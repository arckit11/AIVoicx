package com.vnova.ai.llm.usage;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface LlmUsageRepository extends JpaRepository<LlmUsageRecord, UUID> {
    List<LlmUsageRecord> findByTenantIdAndCapturedAtBetween(String tenantId, Instant from, Instant to);
}

