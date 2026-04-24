package com.vnova.observability.event;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Utility to mask sensitive information (PII, tokens, credit cards) in event metadata.
 */
public final class MetadataMasker {

    private static final String MASK = "********";
    private static final Set<String> SENSITIVE_KEYS = Set.of(
            "password", "token", "apiKey", "authorization", 
            "creditCard", "email", "phone"
    );

    private MetadataMasker() {
        // utility class
    }

    /**
     * Returns a copy of the metadata with sensitive keys masked.
     */
    public static Map<String, Object> mask(Map<String, Object> metadata) {
        if (metadata == null || metadata.isEmpty()) {
            return metadata;
        }

        Map<String, Object> masked = new HashMap<>(metadata);
        for (String key : masked.keySet()) {
            if (isSensitive(key)) {
                masked.put(key, MASK);
            }
        }
        return masked;
    }

    private static boolean isSensitive(String key) {
        if (key == null) return false;
        String lowerKey = key.toLowerCase();
        return SENSITIVE_KEYS.stream().anyMatch(lowerKey::contains);
    }
}
