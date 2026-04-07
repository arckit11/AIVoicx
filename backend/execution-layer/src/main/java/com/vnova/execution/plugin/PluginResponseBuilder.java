package com.vnova.execution.plugin;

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
 */
@Service
public class PluginResponseBuilder {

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

    private Instant generateTimestamp() {
        return Instant.now();
    }

    private static Map<String, Object> immutableCopy(Map<String, Object> source) {
        if (source == null || source.isEmpty()) {
            return Map.of();
        }
        return Collections.unmodifiableMap(new LinkedHashMap<>(source));
    }
}
