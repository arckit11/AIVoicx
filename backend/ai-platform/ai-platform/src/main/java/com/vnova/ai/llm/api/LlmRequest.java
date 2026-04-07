package com.vnova.ai.llm.api;

import java.util.Map;

public record LlmRequest(
        String tenantId,
        String sessionId,
        String requestId,
        String useCase,
        String model,
        String prompt,
        Map<String, Object> metadata
) {
}

