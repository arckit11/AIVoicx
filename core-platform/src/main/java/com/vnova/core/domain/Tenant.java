package com.vnova.core.domain;

/**
 * Pure domain model for a tenant (no JPA annotations).
 */
public class Tenant {

    private String tenantId;
    private String name;
    private String plan;

    public Tenant() {}

    public Tenant(String tenantId, String name, String plan) {
        this.tenantId = tenantId;
        this.name = name;
        this.plan = plan;
    }

    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getPlan() { return plan; }
    public void setPlan(String plan) { this.plan = plan; }
}
