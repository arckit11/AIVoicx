package com.vnova.ai.llm.usage;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Component
public class LoggingLlmUsageEventPublisher implements LlmUsageEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(LoggingLlmUsageEventPublisher.class);

    private final ObjectMapper objectMapper;

    public LoggingLlmUsageEventPublisher(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    @Async("llmUsageExecutor")
    public void publish(LlmUsageEvent event) {
        try {
            log.info("Publishing LLM usage event: {}", objectMapper.writeValueAsString(event));
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize LLM usage event", e);
        }
    }
}

