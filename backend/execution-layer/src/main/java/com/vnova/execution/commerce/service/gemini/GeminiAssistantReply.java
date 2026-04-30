package com.vnova.execution.commerce.service.gemini;

public record GeminiAssistantReply(
        String text,
        String model,
        String responseId
) {
}
