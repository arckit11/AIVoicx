package com.vnova.llm.response;

import java.util.Map;
import java.util.Objects;

public class LLMResponse {

    private String intent;
    private String action;
    private Map<String, Object> parameters;
    private double confidence;

    public LLMResponse() {
    }

    public LLMResponse(String intent, String action, Map<String, Object> parameters, double confidence) {
        this.intent = intent;
        this.action = action;
        this.parameters = parameters;
        this.confidence = confidence;
    }

    public String getIntent() {
        return intent;
    }

    public void setIntent(String intent) {
        this.intent = intent;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public Map<String, Object> getParameters() {
        return parameters;
    }

    public void setParameters(Map<String, Object> parameters) {
        this.parameters = parameters;
    }

    public double getConfidence() {
        return confidence;
    }

    public void setConfidence(double confidence) {
        this.confidence = confidence;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof LLMResponse)) {
            return false;
        }
        LLMResponse that = (LLMResponse) o;
        return Double.compare(that.confidence, confidence) == 0
                && Objects.equals(intent, that.intent)
                && Objects.equals(action, that.action)
                && Objects.equals(parameters, that.parameters);
    }

    @Override
    public int hashCode() {
        return Objects.hash(intent, action, parameters, confidence);
    }
}
