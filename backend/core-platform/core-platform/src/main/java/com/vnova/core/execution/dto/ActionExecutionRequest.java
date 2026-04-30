package com.vnova.core.execution.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.Map;

public record ActionExecutionRequest(
        @NotBlank String action,
        @NotNull Map<String, Object> payload,
        String sessionId,
        String correlationId
) {
}
