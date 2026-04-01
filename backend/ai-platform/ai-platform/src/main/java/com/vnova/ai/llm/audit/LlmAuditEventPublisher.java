package com.vnova.ai.llm.audit;

public interface LlmAuditEventPublisher {
    void publish(LlmAuditEvent event);
}
