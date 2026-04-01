package com.vnova.contracts.plugin;

import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Represents a response sent from a plugin executor back to the Core AI platform.
 *
 * <p>Contract fields:</p>
 * <ul>
 *   <li>{@code status}       — SUCCESS or FAILURE</li>
 *   <li>{@code action}       — the action that was executed</li>
 *   <li>{@code data}         — result data (empty map on failure)</li>
 *   <li>{@code errorCode}    — machine-readable error code (null on success)</li>
 *   <li>{@code errorMessage} — human-readable error description (null on success)</li>
 *   <li>{@code correlationId} — propagated from the originating command</li>
 *   <li>{@code timestamp}    — when this response was created</li>
 * </ul>
 *
 * <p>Pure Java — no Spring, no provider-specific annotations.</p>
 *
 * @param status        outcome status
 * @param action        the action that was executed
 * @param data          result data (defensively copied)
 * @param errorCode     machine-readable error code, nullable
 * @param errorMessage  human-readable error message, nullable
 * @param correlationId propagated correlation identifier
 * @param timestamp     response creation timestamp
 */
public record PluginResponse(
        PluginResponseStatus status,
        PluginAction action,
        Map<String, Object> data,
        String errorCode,
        String errorMessage,
        String correlationId,
        Instant timestamp
) {
    /**
     * Compact constructor — defensively copies data to an unmodifiable map.
     */
    public PluginResponse {
        data = immutableCopy(data);
    }

    // ── Factory Methods ──────────────────────────────────────────────

    /**
     * Creates a successful response, propagating the correlation ID from the command.
     *
     * @param command the originating command
     * @param data    result data
     * @return a SUCCESS response
     */
    public static PluginResponse success(PluginCommand command, Map<String, Object> data) {
        return new PluginResponse(
                PluginResponseStatus.SUCCESS,
                command.action(),
                data,
                null,
                null,
                command.correlationId(),
                Instant.now()
        );
    }

    /**
     * Creates a failure response, propagating the correlation ID from the command.
     *
     * @param command      the originating command
     * @param errorCode    machine-readable error code
     * @param errorMessage human-readable error description
     * @return a FAILURE response
     */
    public static PluginResponse failure(PluginCommand command, String errorCode, String errorMessage) {
        return new PluginResponse(
                PluginResponseStatus.FAILURE,
                command.action(),
                Map.of(),
                errorCode,
                errorMessage,
                command.correlationId(),
                Instant.now()
        );
    }

    // ── Internal ─────────────────────────────────────────────────────

    private static Map<String, Object> immutableCopy(Map<String, Object> source) {
        if (source == null || source.isEmpty()) {
            return Map.of();
        }
        return Collections.unmodifiableMap(new LinkedHashMap<>(source));
    }
}
