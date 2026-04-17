package com.vnova.execution.plugin.model;

import java.time.Instant;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Response DTO for action execution requests.
 *
 * Returned to Core Platform after processing by ActionDispatcher.
 *
 * ✓ SIMPLE: Contains success status, message, and optional data
 * ✓ TRACEABLE: Includes timestamp for debugging
 * ✓ CONSISTENT: Standard response format for all actions
 * ✓ FLEXIBLE: Can return action-specific data in the data field
 */
@Deprecated
public class ActionExecutionResponse {

    private boolean success;

    private String message;

    @JsonProperty("timestamp")
    private Instant timestamp;

    @JsonProperty("action_id")
    private String actionId;

    @JsonProperty("data")
    private Map<String, Object> data;

    public ActionExecutionResponse() {
        this.timestamp = Instant.now();
    }

    public ActionExecutionResponse(boolean success, String message) {
        this.success = success;
        this.message = message;
        this.timestamp = Instant.now();
    }

    public ActionExecutionResponse(boolean success, String message, String actionId) {
        this.success = success;
        this.message = message;
        this.actionId = actionId;
        this.timestamp = Instant.now();
    }

    public ActionExecutionResponse(boolean success, String message, String actionId, Map<String, Object> data) {
        this.success = success;
        this.message = message;
        this.actionId = actionId;
        this.data = data;
        this.timestamp = Instant.now();
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Instant timestamp) {
        this.timestamp = timestamp;
    }

    public String getActionId() {
        return actionId;
    }

    public void setActionId(String actionId) {
        this.actionId = actionId;
    }

    public Map<String, Object> getData() {
        return data;
    }

    public void setData(Map<String, Object> data) {
        this.data = data;
    }

    @Override
    public String toString() {
        return "ActionExecutionResponse{" +
                "success=" + success +
                ", message='" + message + '\'' +
                ", actionId='" + actionId + '\'' +
                ", timestamp=" + timestamp +
                ", data=" + data +
                '}';
    }
}
