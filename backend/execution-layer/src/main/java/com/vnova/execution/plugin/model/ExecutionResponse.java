package com.vnova.execution.plugin.model;

import java.util.LinkedHashMap;
import java.util.Map;

public class ExecutionResponse extends LinkedHashMap<String, Object> {

    private final boolean success;
    private final Object data;
    private final String error;
    private final String message;
    private final Map<String, Object> metadata;

    public ExecutionResponse(boolean success, Object data, String error, String message, Map<String, Object> metadata) {
        if (success && error != null) {
            throw new IllegalArgumentException("error must be null when success is true");
        }
        if (!success && data != null) {
            throw new IllegalArgumentException("data must be null when success is false");
        }
        if (metadata == null) {
            throw new IllegalArgumentException("metadata must not be null");
        }

        this.success = success;
        this.data = data;
        this.error = error;
        this.message = message;
        this.metadata = metadata;

        super.put("success", success);
        if (success) {
            super.put("data", data);
        } else {
            super.put("error", error);
        }
        super.put("message", message);
        super.put("metadata", metadata);
    }

    public boolean isSuccess() {
        return success;
    }

    public Object getData() {
        return data;
    }

    public String getError() {
        return error;
    }

    public String getMessage() {
        return message;
    }

    public Map<String, Object> getMetadata() {
        return metadata;
    }
}
