package com.vnova.core.memory.guard;

import com.vnova.core.memory.policy.ProtectedContextKeys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Validates that context mutation operations do not accidentally
 * remove or null-out protected business-critical keys.
 * <p>
 * This guard sits in front of {@code updateContext()} and
 * {@code clearContext()}
 * to prevent accidental loss of cart state, checkout stage, payment intent,
 * order confirmation, or system flags.
 */
@Component
public class ProtectedContextValidator {

    private static final Logger log = LoggerFactory.getLogger(ProtectedContextValidator.class);

    private final ProtectedContextKeys protectedKeys;

    public ProtectedContextValidator(ProtectedContextKeys protectedKeys) {
        this.protectedKeys = protectedKeys;
    }

    /**
     * Strips null-assignments for protected keys from a context update.
     * Setting a protected key to {@code null} is interpreted as an accidental
     * deletion attempt and is silently filtered out with a warning.
     * <p>
     * Non-null updates to protected keys are allowed (you can <em>update</em> cart
     * state, just not <em>delete</em> it through the generic context API).
     *
     * @param contextUpdates the raw updates from the caller
     * @return a sanitised copy with null-protected-key entries removed
     */
    public Map<String, Object> sanitizeUpdates(Map<String, Object> contextUpdates) {
        if (contextUpdates == null || contextUpdates.isEmpty()) {
            return Map.of();
        }

        Map<String, Object> sanitized = new HashMap<>(contextUpdates);
        List<String> blocked = sanitized.entrySet().stream()
                .filter(e -> e.getValue() == null && protectedKeys.isProtected(e.getKey()))
                .map(Map.Entry::getKey)
                .toList();

        if (!blocked.isEmpty()) {
            log.warn("Blocked null-assignment to protected context keys: {}. " +
                    "Use the domain-specific API to clear business state.", blocked);
            blocked.forEach(sanitized::remove);
        }

        return sanitized;
    }

    /**
     * Preserves protected entries during a {@code clearContext()} operation.
     * Returns a map that should be persisted instead of an empty one,
     * containing only the protected key-value pairs from the existing context.
     *
     * @param existingContext the current context metadata before clearing
     * @return a map containing only the protected entries to re-persist
     */
    public Map<String, Object> preserveProtectedOnClear(Map<String, Object> existingContext) {
        if (existingContext == null || existingContext.isEmpty()) {
            return Map.of();
        }
        Map<String, Object> preserved = protectedKeys.filterProtected(existingContext);
        if (!preserved.isEmpty()) {
            log.info("clearContext() preserving {} protected keys: {}",
                    preserved.size(), preserved.keySet());
        }
        return preserved;
    }
}
