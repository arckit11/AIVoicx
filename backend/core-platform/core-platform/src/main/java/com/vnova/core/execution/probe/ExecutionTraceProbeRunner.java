package com.vnova.core.execution.probe;

import com.vnova.contracts.llm.LLMRequest;
import com.vnova.core.logging.AuditEventService;
import com.vnova.contracts.llm.LLMService;
import java.time.Instant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;

/**
 * Dev-only runner that seeds tenant/user/session records and triggers one traced LLM call.
 */
@Component
@ConditionalOnProperty(prefix = "vnova.probe.execution-trace", name = "enabled", havingValue = "true")
public class ExecutionTraceProbeRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(ExecutionTraceProbeRunner.class);

    private final DatabaseClient databaseClient;
    private final LLMService llmService;
    private final AuditEventService auditEventService;

    public ExecutionTraceProbeRunner(
            DatabaseClient databaseClient,
            LLMService llmService,
            AuditEventService auditEventService) {
        this.databaseClient = databaseClient;
        this.llmService = llmService;
        this.auditEventService = auditEventService;
    }

    @Override
    public void run(String... args) {
        UUID tenantId = UUID.fromString(System.getenv().getOrDefault("VNOVA_PROBE_TENANT_ID", UUID.randomUUID().toString()));
        UUID userId = UUID.fromString(System.getenv().getOrDefault("VNOVA_PROBE_USER_ID", UUID.randomUUID().toString()));
        UUID sessionId = UUID.randomUUID();
        String externalUserId = "probe-user-" + userId;
        String tenantSlug = "probe-tenant-" + tenantId.toString().substring(0, 8);
        String prompt = System.getenv().getOrDefault("VNOVA_PROBE_PROMPT", "trace probe");

        seedTenantUserAndSession(tenantId, userId, sessionId, tenantSlug, externalUserId);
        log.info("PROBE_SESSION sessionId={} tenantId={} userId={}",
                sessionId,
                tenantId,
                userId);

        LLMRequest request = LLMRequest.of(prompt);
        request.setSessionId(sessionId.toString());
        request.setTenantId(tenantId.toString());

        auditEventService.recordDecisionEventReactive(
                        null,
                        tenantId.toString(),
                        sessionId.toString(),
                        "probe-decision-agent",
                        "PROBE_DECISION_RECORDED",
                        "RECORDED",
                        "prompt=" + prompt,
                        "probeDecision=LLM_REQUEST_ACCEPTED",
                        "probe=true")
                .then(llmService.generateReactive(request))
                .doOnNext(response -> log.info("PROBE_RESPONSE content={} model={} provider={}",
                        response.getContent(),
                        response.getModel(),
                        response.getProviderName()))
                .toFuture()
                .join();
    }

    private void seedTenantUserAndSession(
            UUID tenantId,
            UUID userId,
            UUID sessionId,
            String tenantSlug,
            String externalUserId) {
        seedTenant(tenantId, tenantSlug)
                .then(seedUser(tenantId, userId, externalUserId))
                .then(seedSession(tenantId, userId, sessionId))
                .toFuture()
                .join();
    }

    private reactor.core.publisher.Mono<Void> seedTenant(UUID tenantId, String tenantSlug) {
        return databaseClient.sql("""
                INSERT INTO tenants (id, name, slug, plan, active, created_at, updated_at)
                VALUES (:id, :name, :slug, 'probe', TRUE, :now, :now)
                ON CONFLICT (id) DO NOTHING
                """)
                .bind("id", tenantId)
                .bind("name", "Execution Trace Probe Tenant")
                .bind("slug", tenantSlug)
                .bind("now", Instant.now())
                .fetch()
                .rowsUpdated()
                .then();
    }

    private reactor.core.publisher.Mono<Void> seedUser(UUID tenantId, UUID userId, String externalUserId) {
        return databaseClient.sql("""
                INSERT INTO users (id, tenant_id, external_id, display_name, created_at, updated_at)
                VALUES (:id, :tenantId, :externalId, :displayName, :now, :now)
                ON CONFLICT (tenant_id, external_id) DO NOTHING
                """)
                .bind("id", userId)
                .bind("tenantId", tenantId)
                .bind("externalId", externalUserId)
                .bind("displayName", "Execution Trace Probe User")
                .bind("now", Instant.now())
                .fetch()
                .rowsUpdated()
                .then();
    }

    private reactor.core.publisher.Mono<Void> seedSession(UUID tenantId, UUID userId, UUID sessionId) {
        return databaseClient.sql("""
                INSERT INTO sessions (id, tenant_id, user_id, started_at, last_active_at, created_at, updated_at, session_id)
                VALUES (:id, :tenantId, :userId, :now, :now, :now, :now, :sessionKey)
                ON CONFLICT (id) DO NOTHING
                """)
                .bind("id", sessionId)
                .bind("tenantId", tenantId)
                .bind("userId", userId)
                .bind("now", Instant.now())
                .bind("sessionKey", sessionId.toString())
                .fetch()
                .rowsUpdated()
                .then();
    }
}
