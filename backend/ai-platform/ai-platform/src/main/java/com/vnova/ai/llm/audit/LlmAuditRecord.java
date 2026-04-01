package com.vnova.ai.llm.audit;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import com.vnova.ai.utils.DeterministicUUID; 
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "llm_audit",
        indexes = {
                @Index(name = "idx_llm_audit_tenant_time", columnList = "tenant_id,event_timestamp"),
                @Index(name = "idx_llm_audit_request_id", columnList = "request_id"),
                @Index(name = "idx_llm_audit_session_id", columnList = "session_id"),
                @Index(name = "idx_llm_audit_provider_model", columnList = "provider,model"),
                @Index(name = "idx_llm_audit_correlation_id", columnList = "correlation_id")
        })
public class LlmAuditRecord {

    @Id
    @Column(name = "audit_id", nullable = false)
    private UUID auditId;

    @Column(name = "tenant_id", nullable = false, length = 100)
    private String tenantId;

    @Column(name = "session_id", nullable = false, length = 100)
    private String sessionId;

    @Column(name = "request_id", nullable = false, length = 100)
    private String requestId;

    @Column(name = "correlation_id", length = 100)
    private String correlationId;

    @Column(name = "provider", nullable = false, length = 50)
    private String provider;

    @Column(name = "model", nullable = false, length = 100)
    private String model;

    @Column(name = "use_case", nullable = false, length = 100)
    private String useCase;

    @Column(name = "endpoint", nullable = false, length = 150)
    private String endpoint;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private LlmAuditStatus status;

    @Column(name = "blocked", nullable = false)
    private boolean blocked;

    @Column(name = "sanitization_action", nullable = false, length = 20)
    private String sanitizationAction;

    @Column(name = "sanitization_rules", nullable = false, length = 500)
    private String sanitizationRules;

    @Column(name = "sanitized_prompt", columnDefinition = "TEXT")
    private String sanitizedPrompt;

    @Column(name = "prompt_hash", length = 64)
    private String promptHash;

    @Column(name = "token_usage_reference", length = 100)
    private String tokenUsageReference;

    @Column(name = "error_type", length = 100)
    private String errorType;

    @Column(name = "error_message", length = 500)
    private String errorMessage;

    @Column(name = "event_timestamp", nullable = false)
    private Instant eventTimestamp;

    @Column(name = "schema_version", nullable = false, length = 10)
    private String schemaVersion;

    protected LlmAuditRecord() {
    }

    public static LlmAuditRecord from(
            String tenantId,
            String sessionId,
            String requestId,
            String correlationId,
            String provider,
            String model,
            String useCase,
            String endpoint,
            LlmAuditStatus status,
            boolean blocked,
            String sanitizationAction,
            String sanitizationRules,
            String sanitizedPrompt,
            String promptHash,
            String tokenUsageReference,
            String errorType,
            String errorMessage,
            Instant eventTimestamp
    ) {
        LlmAuditRecord record = new LlmAuditRecord();
 long seed = (tenantId + requestId + eventTimestamp.toEpochMilli()).hashCode(); // single-threaded
record.auditId = DeterministicUUID.fromSeed(seed);
        record.tenantId = tenantId;
        record.sessionId = sessionId;
        record.requestId = requestId;
        record.correlationId = correlationId;
        record.provider = provider;
        record.model = model;
        record.useCase = useCase;
        record.endpoint = endpoint;
        record.status = status;
        record.blocked = blocked;
        record.sanitizationAction = sanitizationAction;
        record.sanitizationRules = sanitizationRules;
        record.sanitizedPrompt = sanitizedPrompt;
        record.promptHash = promptHash;
        record.tokenUsageReference = tokenUsageReference;
        record.errorType = errorType;
        record.errorMessage = errorMessage;
        record.eventTimestamp = eventTimestamp;
        record.schemaVersion = "v1";
        return record;
    }

    public UUID getAuditId() {
        return auditId;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getSessionId() {
        return sessionId;
    }

    public String getRequestId() {
        return requestId;
    }

    public String getCorrelationId() {
        return correlationId;
    }

    public String getProvider() {
        return provider;
    }

    public String getModel() {
        return model;
    }

    public String getUseCase() {
        return useCase;
    }

    public String getEndpoint() {
        return endpoint;
    }

    public LlmAuditStatus getStatus() {
        return status;
    }

    public boolean isBlocked() {
        return blocked;
    }

    public String getSanitizationAction() {
        return sanitizationAction;
    }

    public String getSanitizationRules() {
        return sanitizationRules;
    }

    public String getSanitizedPrompt() {
        return sanitizedPrompt;
    }

    public String getPromptHash() {
        return promptHash;
    }

    public String getTokenUsageReference() {
        return tokenUsageReference;
    }

    public String getErrorType() {
        return errorType;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public Instant getEventTimestamp() {
        return eventTimestamp;
    }

    public String getSchemaVersion() {
        return schemaVersion;
    }
}
