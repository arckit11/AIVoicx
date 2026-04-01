package com.vnova.ai.llm.audit;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface LlmAuditRepository extends JpaRepository<LlmAuditRecord, UUID> {
    List<LlmAuditRecord> findByRequestIdOrderByEventTimestampAsc(String requestId);

    List<LlmAuditRecord> findByCorrelationIdOrderByEventTimestampAsc(String correlationId);

    List<LlmAuditRecord> findByTenantIdAndEventTimestampBetweenOrderByEventTimestampAsc(
            String tenantId,
            Instant from,
            Instant to
    );

    List<LlmAuditRecord> findBySessionIdOrderByEventTimestampAsc(String sessionId);

    List<LlmAuditRecord> findByTenantIdAndProviderAndModelAndEventTimestampBetweenOrderByEventTimestampAsc(
            String tenantId,
            String provider,
            String model,
            Instant from,
            Instant to
    );
}
