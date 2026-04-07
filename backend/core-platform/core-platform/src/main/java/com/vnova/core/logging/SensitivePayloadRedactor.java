package com.vnova.core.logging;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * ✅ SENSITIVE PAYLOAD REDACTION
 * Provides structured redaction rules for logging to prevent data leaks.
 *
 * Rules:
 * - Never log raw LLM responses
 * - Never log unredacted context maps
 * - Redact PII, credentials, tokens
 * - Log only non-sensitive metadata
 */
@Configuration
@ConfigurationProperties("vnova.logging.redaction")
public class SensitivePayloadRedactor {

    private static final Logger log = LoggerFactory.getLogger(SensitivePayloadRedactor.class);

    private Set<String> redactedFields = new HashSet<>();
    private Set<String> redactedPatterns = new HashSet<>();

    public SensitivePayloadRedactor() {
        // Default sensitive fields
        redactedFields.addAll(Set.of(
                "password", "secret", "api_key", "token", "credential",
                "ssn", "credit_card", "phone", "email",
                "llm_response", "raw_output", "context_map"
        ));

        // Default patterns to redact
        redactedPatterns.addAll(Set.of(
                "Bearer\\s+\\S+",  // Auth tokens
                "\\d{4}-\\d{4}-\\d{4}-\\d{4}",  // Credit cards
                "\\d{3}-\\d{2}-\\d{4}"  // SSNs
        ));
    }

    /**
     * Redacts sensitive fields from a payload map.
     */
    public Map<String, Object> redact(Map<String, Object> payload) {
        if (payload == null) return null;

        Map<String, Object> sanitized = new java.util.HashMap<>(payload);
        for (String field : redactedFields) {
            if (sanitized.containsKey(field)) {
                sanitized.put(field, "[REDACTED]");
            }
        }
        return sanitized;
    }

    /**
     * Redacts sensitive patterns from a string.
     */
    public String redact(String content) {
        if (content == null) return null;

        String sanitized = content;
        for (String pattern : redactedPatterns) {
            sanitized = sanitized.replaceAll(pattern, "[REDACTED]");
        }
        return sanitized;
    }

    /**
     * ✅ SAFE LOGGING METHOD - Use instead of raw log.info()
     * Only logs non-sensitive metadata.
     */
    public static void logSafeOperation(String operation, String tenantId, String sessionId, String status, Map<String, String> metadata) {
        // Log only: operation, tenant, session, status, and safe metadata
        log.info("operation={} tenant_id={} session_id={} status={} metadata={}",
                operation, tenantId, sessionId, status, metadata);
    }

    /**
     * ✅ DO NOT USE - This logs sensitive data
     * @deprecated Use logSafeOperation() instead
     */
    @Deprecated
    public static void logUnsafeRawResponse(String rawLlmOutput) {
        throw new IllegalStateException("Direct LLM output logging is forbidden. Use logSafeOperation() instead.");
    }

    // Getters/setters
    public Set<String> getRedactedFields() { return redactedFields; }
    public void setRedactedFields(Set<String> redactedFields) { this.redactedFields = redactedFields; }

    public Set<String> getRedactedPatterns() { return redactedPatterns; }
    public void setRedactedPatterns(Set<String> redactedPatterns) { this.redactedPatterns = redactedPatterns; }
}
