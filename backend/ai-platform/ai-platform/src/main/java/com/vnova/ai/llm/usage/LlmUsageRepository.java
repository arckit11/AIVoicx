package com.vnova.ai.llm.usage;

import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;

import java.time.Instant;
import java.util.UUID;

public interface LlmUsageRepository extends ReactiveCrudRepository<LlmUsageRecord, UUID> {
    Flux<LlmUsageRecord> findByTenantIdAndCapturedAtBetween(String tenantId, Instant from, Instant to);
}

