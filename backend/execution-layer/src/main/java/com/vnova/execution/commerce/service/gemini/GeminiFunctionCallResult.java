package com.vnova.execution.commerce.service.gemini;

public record GeminiFunctionCallResult(
        GeminiFunctionCall functionCall,
        String model,
        String responseId
) {
}
