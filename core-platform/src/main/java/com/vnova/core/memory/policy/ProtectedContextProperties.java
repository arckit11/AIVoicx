package com.vnova.core.memory.policy;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.util.ArrayList;
import java.util.List;

/**
 * Configuration properties for protected context keys.
 * Binds to {@code memory.context.protected-keys} in the application
 * configuration.
 * <p>
 * Protected keys are business-critical context entries that must never
 * be pruned or summarized away during memory management.
 */
@ConfigurationProperties(prefix = "memory.context")
@Validated
public class ProtectedContextProperties {

    /**
     * Additional context keys to protect from pruning, beyond the defaults.
     * These keys are merged with the built-in defaults (cartState, checkoutStage,
     * paymentIntent, orderConfirmation, systemFlags).
     */
    private List<String> protectedKeys = new ArrayList<>();

    public List<String> getProtectedKeys() {
        return protectedKeys;
    }

    public void setProtectedKeys(List<String> protectedKeys) {
        this.protectedKeys = protectedKeys;
    }
}
