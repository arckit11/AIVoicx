package com.vnova.execution.plugin;

/**
 * Enumeration of available product catalog plugin types.
 * Enables tenant-aware plugin routing and multi-provider support.
 */
public enum PluginType {
    FAKE("fake", "Fake in-memory product catalog for testing"),
    REAL("real", "Postgres-backed product catalog for live product search"),
    SHOPIFY("shopify", "Shopify storefront integration");
    
    private final String code;
    private final String description;
    
    PluginType(String code, String description) {
        this.code = code;
        this.description = description;
    }
    
    public String getCode() {
        return code;
    }
    
    public String getDescription() {
        return description;
    }
    
    public static PluginType fromCode(String code) {
        for (PluginType type : values()) {
            if (type.code.equalsIgnoreCase(code) || type.name().equalsIgnoreCase(code)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown plugin type: " + code);
    }
}
