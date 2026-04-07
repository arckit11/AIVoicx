package com.vnova.ai.llm.security.sanitization;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Component
public class LoggingPromptSecurityEventPublisher implements PromptSecurityEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(LoggingPromptSecurityEventPublisher.class);

    private final ObjectMapper objectMapper;

    public LoggingPromptSecurityEventPublisher(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    @Async("llmUsageExecutor")
    public void publish(PromptSecurityEvent event) {
        try {
            log.info("Publishing prompt security event: {}", objectMapper.writeValueAsString(event));
        } catch (JsonProcessingException ex) {
            log.error("Failed to serialize prompt security event", ex);
        }
    }
}
