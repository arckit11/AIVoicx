package com.vnova.execution.plugin.formatter;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.vnova.execution.plugin.model.ExecutionErrorCode;
import com.vnova.execution.plugin.model.ExecutionResponse;

@Service
public class ExecutionResponseFormatterImpl implements ExecutionResponseFormatter {

    @Override
    public ExecutionResponse success(Object data, String message, String sessionId) {
        return new ExecutionResponse(true, data, null, message, buildMetadata(sessionId));
    }

    @Override
    public ExecutionResponse error(ExecutionErrorCode errorCode, String message, String sessionId) {
        return new ExecutionResponse(false, null, errorCode.name(), message, buildMetadata(sessionId));
    }

    private Map<String, Object> buildMetadata(String sessionId) {
        Map<String, Object> metadata = new LinkedHashMap<>();
        metadata.put("sessionId", sessionId);
        metadata.put("timestamp", Instant.now().toString());
        return metadata;
    }
}
