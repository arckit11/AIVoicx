package com.vnova.ai.llm.usage;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import com.vnova.ai.utils.DeterministicUUID;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

@Table("llm_usage")
public class LlmUsageRecord {

    @Id
    @Column("id")
    private UUID id;

    @Column("tenant_id")
    private String tenantId;

    @Column("session_id")
    private String sessionId;

    @Column("request_id")
    private String requestId;

    @Column("endpoint")
    private String endpoint;

    @Column("use_case")
    private String useCase;

    @Column("provider")
    private String provider;

    @Column("model")
    private String model;

    @Column("prompt_tokens")
    private int promptTokens;

    @Column("completion_tokens")
    private int completionTokens;

    @Column("total_tokens")
    private int totalTokens;

    @Column("thoughts_tokens")
    private int thoughtsTokens;

    @Column("tool_use_prompt_tokens")
    private int toolUsePromptTokens;

    @Column("cached_content_tokens")
    private int cachedContentTokens;

    @Column("estimated_cost")
    private BigDecimal estimatedCost;

    @Column("captured_at")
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

