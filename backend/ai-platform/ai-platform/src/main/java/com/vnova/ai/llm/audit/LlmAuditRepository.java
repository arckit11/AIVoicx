package com.vnova.ai.llm.audit;

import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;

import java.time.Instant;
import java.util.UUID;

public interface LlmAuditRepository extends ReactiveCrudRepository<LlmAuditRecord, UUID> {
    Flux<LlmAuditRecord> findByRequestIdOrderByEventTimestampAsc(String requestId);

    Flux<LlmAuditRecord> findByCorrelationIdOrderByEventTimestampAsc(String correlationId);

    Flux<LlmAuditRecord> findByTenantIdAndEventTimestampBetweenOrderByEventTimestampAsc(
            String tenantId,
            Instant from,
            Instant to
    );

    Flux<LlmAuditRecord> findBySessionIdOrderByEventTimestampAsc(String sessionId);

    Flux<LlmAuditRecord> findByTenantIdAndProviderAndModelAndEventTimestampBetweenOrderByEventTimestampAsc(
            String tenantId,
            String provider,
            String model,
            Instant from,
            Instant to
    );
}
