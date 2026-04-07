package com.vnova.contracts.plugin;

import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Represents a command sent from the Core AI platform to a plugin executor.
 *
 * <p>Contract fields:</p>
 * <ul>
 *   <li>{@code action}        — which plugin action to execute</li>
 *   <li>{@code payload}       — action-specific data (JSON object)</li>
 *   <li>{@code sessionId}     — current user session</li>
 *   <li>{@code tenantId}      — tenant the request belongs to</li>
 *   <li>{@code correlationId} — unique ID for tracing the request end-to-end</li>
 *   <li>{@code timestamp}     — when the command was created</li>
 * </ul>
 *
 * <p>Pure Java — no Spring, no provider-specific annotations.</p>
 *
 * @param action        the plugin action to execute
 * @param payload       action-specific key-value data (defensively copied to an unmodifiable map)
 * @param sessionId     current session identifier
 * @param tenantId      tenant identifier
 * @param correlationId unique correlation identifier for tracing
 * @param timestamp     command creation timestamp
 */
public record PluginCommand(
        PluginAction action,
        Map<String, Object> payload,
        String sessionId,
        String tenantId,
        String correlationId,
        Instant timestamp
) {
    /**
     * Compact constructor — defensively copies the payload to an unmodifiable map.
     */
    public PluginCommand {
        payload = immutableCopy(payload);
    }

    private static Map<String, Object> immutableCopy(Map<String, Object> source) {
        if (source == null || source.isEmpty()) {
            return Map.of();
        }
        return Collections.unmodifiableMap(new LinkedHashMap<>(source));
    }
}
