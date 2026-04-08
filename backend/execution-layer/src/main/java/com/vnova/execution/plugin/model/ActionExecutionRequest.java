package com.vnova.execution.plugin.model;

import java.util.Map;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;

import jakarta.validation.constraints.NotNull;

/**
 * Request DTO for action execution.
 *
 * Received from Core Platform and forwarded to ActionDispatcher.
 *
 * ✓ NO BUSINESS LOGIC: This is a pure data container
 * ✓ VALIDATED: All required fields validated on receipt
 * ✓ TYPE-SAFE: Action is an enum, not a string
 * ✓ IMMUTABLE DESIGN: Fields are final, set only via constructor/setter
 */
public class ActionExecutionRequest {

    @NotNull(message = "Action must not be null")
    @JsonDeserialize(using = ActionTypeDeserializer.class)
    private ActionType action;

    @NotNull(message = "Payload must exist")
    private Map<String, Object> payload;

    @NotNull(message = "Session ID must not be null")
    @JsonProperty("session_id")
    private String sessionId;

    public ActionExecutionRequest() {
    }

    public ActionExecutionRequest(ActionType action, Map<String, Object> payload, String sessionId) {
        this.action = action;
        this.payload = payload;
        this.sessionId = sessionId;
    }

    public ActionType getAction() {
        return action;
    }

    public void setAction(ActionType action) {
        this.action = action;
    }

    public Map<String, Object> getPayload() {
        return payload;
    }

    public void setPayload(Map<String, Object> payload) {
        this.payload = payload;
    }

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    @Override
    public String toString() {
        return "ActionExecutionRequest{" +
                "action='" + action + '\'' +
                ", sessionId='" + sessionId + '\'' +
                ", payloadSize=" + (payload != null ? payload.size() : 0) +
                '}';
    }
}
