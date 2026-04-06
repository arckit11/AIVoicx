package com.vnova.ai.llm.usage;

public interface LlmUsageEventPublisher {
    void publish(LlmUsageEvent event);
}

