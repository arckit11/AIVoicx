package com.vnova.ai.llm.security.sanitization;

import com.vnova.ai.llm.api.LlmRequest;

public interface PromptSanitizer {
    PromptSanitizationResult sanitize(LlmRequest request, String provider, String model);
}
