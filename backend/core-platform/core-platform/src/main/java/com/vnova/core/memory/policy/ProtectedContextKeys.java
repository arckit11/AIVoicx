package com.vnova.core.memory.policy;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Registry of context metadata keys that are immune to pruning.
 * <p>
 * Business-critical state — cart, checkout, payment, order confirmation,
 * and system flags — must survive any pruning or summarization cycle.
 * This registry provides a single source of truth for which keys are protected.
 */
@Component
public class ProtectedContextKeys {

    private static final Logger log = LoggerFactory.getLogger(ProtectedContextKeys.class);

    /** Built-in protected keys representing critical business state. */
    public static final String CART_STATE = "cartState";
    public static final String CHECKOUT_STAGE = "checkoutStage";
    public static final String PAYMENT_INTENT = "paymentIntent";
    public static final String ORDER_CONFIRMATION = "orderConfirmation";
    public static final String SYSTEM_FLAGS = "systemFlags";

    private static final Set<String> DEFAULT_KEYS = Set.of(
            CART_STATE, CHECKOUT_STAGE, PAYMENT_INTENT,
            ORDER_CONFIRMATION, SYSTEM_FLAGS);

    private final Set<String> allProtectedKeys;

    public ProtectedContextKeys(ProtectedContextProperties properties) {
        Set<String> merged = new LinkedHashSet<>(DEFAULT_KEYS);
        if (properties.getKeys() != null && !properties.getKeys().isEmpty()) {
            merged.addAll(properties.getKeys());
            log.info("Protected context keys configured: {} (includes {} custom keys)",
                    merged.size(), properties.getKeys().size());
        } else {
            log.info("Protected context keys configured: {} (defaults only)", merged.size());
        }
        this.allProtectedKeys = Collections.unmodifiableSet(merged);
    }

    /**
     * @return true if the given key is protected from pruning.
     */
    public boolean isProtected(String key) {
        return key != null && allProtectedKeys.contains(key);
    }

    /**
     * @return an unmodifiable view of all protected key names.
     */
    public Set<String> getAll() {
        return allProtectedKeys;
    }

    /**
     * Extracts only the protected entries from the given context map.
     *
     * @param contextMetadata the full context map
     * @return a new map containing only protected key-value pairs
     */
    public Map<String, Object> filterProtected(Map<String, Object> contextMetadata) {
        if (contextMetadata == null || contextMetadata.isEmpty()) {
            return Map.of();
        }
        Map<String, Object> result = new HashMap<>();
        for (Map.Entry<String, Object> entry : contextMetadata.entrySet()) {
            if (isProtected(entry.getKey())) {
                result.put(entry.getKey(), entry.getValue());
            }
        }
        return Collections.unmodifiableMap(result);
    }

    /**
     * Extracts only the prunable (non-protected) entries from the given context
     * map.
     *
     * @param contextMetadata the full context map
     * @return a new map containing only prunable key-value pairs
     */
    public Map<String, Object> filterPrunable(Map<String, Object> contextMetadata) {
        if (contextMetadata == null || contextMetadata.isEmpty()) {
            return Map.of();
        }
        Map<String, Object> result = new HashMap<>();
        for (Map.Entry<String, Object> entry : contextMetadata.entrySet()) {
            if (!isProtected(entry.getKey())) {
                result.put(entry.getKey(), entry.getValue());
            }
        }
        return Collections.unmodifiableMap(result);
    }
}
