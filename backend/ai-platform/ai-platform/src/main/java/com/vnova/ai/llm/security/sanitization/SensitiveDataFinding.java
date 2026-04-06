package com.vnova.ai.llm.security.sanitization;

public record SensitiveDataFinding(
        SanitizationRule rule,
        String location
) {
}
