package com.vnova.core.plugin;

import com.vnova.contracts.plugin.PluginAction;
import com.vnova.contracts.plugin.PluginCommand;
import com.vnova.contracts.plugin.PluginResponse;
import com.vnova.contracts.plugin.PluginResponseStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Service responsible for constructing standardized {@link PluginResponse}s.
 *
 * <p>Ensures that all responses:</p>
 * <ul>
 *   <li>Have a generated ISO 8601 timestamp</li>
 *   <li>Properly attach the originating correlation ID</li>
 *   <li>Follow the exact schema expected by the Core platform</li>
 * </ul>
 */
@Service
public class PluginResponseBuilder {

    /**
     * Builds a structured SUCCESS response.
     *
     * @param command the originating plugin command
     * @param data    the result data from the handler
     * @return a formatted SUCCESS PluginResponse
     */
    public PluginResponse buildSuccess(PluginCommand command, Map<String, Object> data) {
        return new PluginResponse(
                PluginResponseStatus.SUCCESS,
                command != null ? command.action() : null,
                immutableCopy(data),
                null,
                null,
                command != null ? command.correlationId() : "UNKNOWN",
                generateTimestamp()
        );
    }

    /**
     * Builds a structured FAILURE response.
     *
     * @param command      the originating plugin command (can be null if validation failed early)
     * @param errorCode    a machine-readable error code
     * @param errorMessage a human-readable explanation
     * @return a formatted FAILURE PluginResponse
     */
    public PluginResponse buildFailure(PluginCommand command, String errorCode, String errorMessage) {
        return new PluginResponse(
                PluginResponseStatus.FAILURE,
                command != null ? command.action() : null,
                Map.of(),
                errorCode,
                errorMessage,
                command != null ? command.correlationId() : "UNKNOWN",
                generateTimestamp()
        );
    }

    // ── Internal ─────────────────────────────────────────────────────

    private Instant generateTimestamp() {
        return Instant.now(); // Jackson serializes Instant as ISO 8601 string by default
    }

    private static Map<String, Object> immutableCopy(Map<String, Object> source) {
        if (source == null || source.isEmpty()) {
            return Map.of();
        }
        return Collections.unmodifiableMap(new LinkedHashMap<>(source));
    }
}
