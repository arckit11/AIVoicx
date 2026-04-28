package com.vnova.ai.llm.audit;

import com.vnova.ai.utils.DeterministicUUID; 
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

@Table("llm_audit")
public class LlmAuditRecord {

    @Id
    @Column("audit_id")
    private UUID auditId;

    @Column("tenant_id")
    private String tenantId;

    @Column("session_id")
    private String sessionId;

    @Column("request_id")
    private String requestId;

    @Column("correlation_id")
    private String correlationId;

    @Column("provider")
    private String provider;

    @Column("model")
    private String model;

    @Column("use_case")
    private String useCase;

    @Column("endpoint")
    private String endpoint;

    @Column("status")
    private LlmAuditStatus status;

    @Column("blocked")
    private boolean blocked;

    @Column("sanitization_action")
    private String sanitizationAction;

    @Column("sanitization_rules")
    private String sanitizationRules;

    @Column("sanitized_prompt")
    private String sanitizedPrompt;

    @Column("prompt_hash")
    private String promptHash;

    @Column("token_usage_reference")
    private String tokenUsageReference;

    @Column("error_type")
    private String errorType;

    @Column("error_message")
    private String errorMessage;

    @Column("event_timestamp")
    private Instant eventTimestamp;

    @Column("schema_version")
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
        long seed = (tenantId + requestId + eventTimestamp.toEpochMilli()).hashCode();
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
