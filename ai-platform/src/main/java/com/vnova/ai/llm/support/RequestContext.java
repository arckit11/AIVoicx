package com.vnova.ai.llm.support;

public record RequestContext(
        String tenantId,
        String sessionId,
        String requestId,
        String endpoint,
        String useCase
) {
}

