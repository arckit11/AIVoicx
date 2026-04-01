package com.vnova.ai.llm.observability.events;

public interface LlmTraceEventPublisher {
    void publish(LlmTraceEvent event);
}
