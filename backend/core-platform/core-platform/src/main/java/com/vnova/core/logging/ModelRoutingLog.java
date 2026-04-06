package com.vnova.core.logging;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;
import java.time.Instant;

@Table("model_routing_logs")
public class ModelRoutingLog {

    @Id
    @Column("id")
    private Long id;

    @Column("tenant_id")
    private String tenantId;

    @Column("timestamp")
    private Instant timestamp;

    @Column("request_id")
    private String requestId;

    @Column("model_name")
    private String modelName;

    @Column("routing_reason")
    private String routingReason;

    @Column("input_type")
    private String inputType;

    @Column("user_id")
    private String userId;

    public ModelRoutingLog() {
        this.timestamp = Instant.now();
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }

    public Instant getTimestamp() { return timestamp; }
    public void setTimestamp(Instant timestamp) { this.timestamp = timestamp; }

    public String getRequestId() { return requestId; }
    public void setRequestId(String requestId) { this.requestId = requestId; }

    public String getModelName() { return modelName; }
    public void setModelName(String modelName) { this.modelName = modelName; }

    public String getRoutingReason() { return routingReason; }
    public void setRoutingReason(String routingReason) { this.routingReason = routingReason; }

    public String getInputType() { return inputType; }
    public void setInputType(String inputType) { this.inputType = inputType; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
}