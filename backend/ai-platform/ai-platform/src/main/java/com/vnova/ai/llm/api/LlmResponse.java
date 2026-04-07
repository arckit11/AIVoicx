package com.vnova.ai.llm.api;

import com.vnova.ai.llm.usage.TokenUsage;

import java.util.Map;

public record LlmResponse(
        String provider,
        String model,
        String responseText,
        String actionEnum,
        Map<String, Object> actionPayload,
        TokenUsage tokenUsage,
        String rawResponseId
) {
}

