package com.vnova.ai.llm.observability.events;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Component
public class LoggingLlmTraceEventPublisher implements LlmTraceEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(LoggingLlmTraceEventPublisher.class);

    private final ObjectMapper objectMapper;

    public LoggingLlmTraceEventPublisher(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    @Async("llmUsageExecutor")
    public void publish(LlmTraceEvent event) {
        try {
            log.info("Publishing LLM trace event: {}", objectMapper.writeValueAsString(event));
        } catch (JsonProcessingException ex) {
            log.error("Failed to serialize LLM trace event", ex);
        }
    }
}
