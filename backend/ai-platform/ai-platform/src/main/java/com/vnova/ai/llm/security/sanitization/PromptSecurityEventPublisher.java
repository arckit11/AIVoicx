package com.vnova.ai.llm.security.sanitization;

public interface PromptSecurityEventPublisher {
    void publish(PromptSecurityEvent event);
}
