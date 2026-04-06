package com.vnova.core.memory.policy;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "memory.protected-context")
public class ProtectedContextProperties {

    private java.util.List<String> keys = java.util.List.of();

    public java.util.List<String> getKeys() {
        return keys;
    }

    public void setKeys(java.util.List<String> keys) {
        this.keys = keys;
    }
}
