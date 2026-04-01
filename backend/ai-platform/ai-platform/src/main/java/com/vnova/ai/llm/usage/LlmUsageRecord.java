package com.vnova.ai.llm.usage;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import com.vnova.ai.utils.DeterministicUUID;

@Entity
@Table(name = "llm_usage",
        indexes = {
                @Index(name = "idx_llm_usage_tenant_time", columnList = "tenant_id,captured_at"),
                @Index(name = "idx_llm_usage_request_id", columnList = "request_id", unique = true),
                @Index(name = "idx_llm_usage_model", columnList = "provider,model")
        })
public class LlmUsageRecord {

    @Id
    private UUID id;

    @Column(name = "tenant_id", nullable = false, length = 100)
    private String tenantId;

    @Column(name = "session_id", nullable = false, length = 100)
    private String sessionId;

    @Column(name = "request_id", nullable = false, length = 100, unique = true)
    private String requestId;

    @Column(name = "endpoint", nullable = false, length = 100)
    private String endpoint;

    @Column(name = "use_case", nullable = false, length = 100)
    private String useCase;

    @Column(name = "provider", nullable = false, length = 50)
    private String provider;

    @Column(name = "model", nullable = false, length = 100)
    private String model;

    @Column(name = "prompt_tokens", nullable = false)
    private int promptTokens;

    @Column(name = "completion_tokens", nullable = false)
    private int completionTokens;

    @Column(name = "total_tokens", nullable = false)
    private int totalTokens;

    @Column(name = "thoughts_tokens", nullable = false)
    private int thoughtsTokens;

    @Column(name = "tool_use_prompt_tokens", nullable = false)
    private int toolUsePromptTokens;

    @Column(name = "cached_content_tokens", nullable = false)
    private int cachedContentTokens;

    @Column(name = "estimated_cost", nullable = false, precision = 19, scale = 8)
    private BigDecimal estimatedCost;

    @Column(name = "captured_at", nullable = false)
    private Instant capturedAt;

    protected LlmUsageRecord() {
    }

    public static LlmUsageRecord from(
            String tenantId,
            String sessionId,
            String requestId,
            String endpoint,
            String useCase,
            TokenUsage usage
    ) {
        LlmUsageRecord record = new LlmUsageRecord();
        long seed = (tenantId + requestId + usage.capturedAt().toEpochMilli()).hashCode();
        record.id = DeterministicUUID.fromSeed(seed);
        record.tenantId = tenantId;
        record.sessionId = sessionId;
        record.requestId = requestId;
        record.endpoint = endpoint;
        record.useCase = useCase;
        record.provider = usage.provider();
        record.model = usage.model();
        record.promptTokens = usage.promptTokens();
        record.completionTokens = usage.completionTokens();
        record.totalTokens = usage.totalTokens();
        record.thoughtsTokens = usage.thoughtsTokens();
        record.toolUsePromptTokens = usage.toolUsePromptTokens();
        record.cachedContentTokens = usage.cachedContentTokens();
        record.estimatedCost = usage.estimatedCost();
        record.capturedAt = usage.capturedAt();
        return record;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getProvider() {
        return provider;
    }

    public String getModel() {
        return model;
    }

    public int getPromptTokens() {
        return promptTokens;
    }

    public int getCompletionTokens() {
        return completionTokens;
    }

    public int getTotalTokens() {
        return totalTokens;
    }

    public BigDecimal getEstimatedCost() {
        return estimatedCost;
    }

    public Instant getCapturedAt() {
        return capturedAt;
    }
}

