package com.vnova.ai.llm.audit;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Component
public class LoggingLlmAuditEventPublisher implements LlmAuditEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(LoggingLlmAuditEventPublisher.class);

    private final ObjectMapper objectMapper;

    public LoggingLlmAuditEventPublisher(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    @Async("llmUsageExecutor")
    public void publish(LlmAuditEvent event) {
        try {
            log.info("Publishing LLM audit event: {}", objectMapper.writeValueAsString(event));
        } catch (JsonProcessingException ex) {
            log.error("Failed to serialize LLM audit event", ex);
        }
    }
}
