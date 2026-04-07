package com.vnova.core.plugin.dto;

import com.vnova.contracts.plugin.PluginAction;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.Map;

/**
 * Public request payload for invoking a plugin action via the REST API.
 */
public record PluginInvokeRequest(
    /**
     * The action enumeration defining the specific plugin to trigger.
     */
    @NotNull(message = "Plugin action must be specified")
    PluginAction action,

    /**
     * The structured payload parameters mapped directly to the plugin's schema bounds.
     */
    @NotNull(message = "Payload map must be provided, even if empty")
    Map<String, Object> payload,

    /**
     * The session ID required to contextually bind execution events and tracing.
     */
    @NotBlank(message = "Session ID is required")
    String sessionId,

    /**
     * Optional client-provided correlation ID for tracing. If null, the server will generate one.
     */
    String correlationId
) {}
