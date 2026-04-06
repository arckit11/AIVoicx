package com.voixnova.core.actions.dto;

import java.util.Map;

/**
 * Represents the action request coming from the AI platform to the Core system.
 */
public class ActionRequest {

    private String action;
    private Map<String, Object> payload;

    public ActionRequest() {
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public Map<String, Object> getPayload() {
        return payload;
    }

    public void setPayload(Map<String, Object> payload) {
        this.payload = payload;
    }
}
