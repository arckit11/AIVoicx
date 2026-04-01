package com.vnova.ai.llm.observability.logging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vnova.ai.llm.security.SecretRedactionUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class LlmSafeLogger {

    private static final Logger log = LoggerFactory.getLogger(LlmSafeLogger.class);

    private final ObjectMapper objectMapper;

    public LlmSafeLogger(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public void info(LlmLogMetadata metadata) {
        log.info("LLM_OBSERVABILITY {}", toJson(metadata));
    }

    public void warn(LlmLogMetadata metadata) {
        log.warn("LLM_OBSERVABILITY {}", toJson(metadata));
    }

    public void error(LlmLogMetadata metadata, Throwable error) {
        String errorClass = error == null ? "UnknownError" : error.getClass().getSimpleName();
        String redactedMessage = error == null ? "" : SecretRedactionUtil.redactErrorMessage(error.getMessage());
        log.error(
                "LLM_OBSERVABILITY {} errorType={} errorMessage={}",
                toJson(metadata),
                errorClass,
                redactedMessage
        );
    }

    private String toJson(LlmLogMetadata metadata) {
        try {
            return objectMapper.writeValueAsString(metadata);
        } catch (JsonProcessingException ex) {
            return "{\"eventName\":\"" + metadata.eventName() + "\",\"requestId\":\""
                    + metadata.requestId() + "\",\"correlationId\":\"" + metadata.correlationId() + "\"}";
        }
    }
}
