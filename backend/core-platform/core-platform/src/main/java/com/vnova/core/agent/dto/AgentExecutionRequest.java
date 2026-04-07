package com.vnova.core.agent.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.Map;

/**
 * Request payload for triggering an agent execution.
 */
public record AgentExecutionRequest(
    @NotBlank(message = "Session ID is required to bind execution history")
    String sessionId,

    @NotNull(message = "Parameters map must be provided, even if empty")
    Map<String, Object> parameters
) {}
