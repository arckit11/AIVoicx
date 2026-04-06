package com.vnova.core.execution.model;

import java.util.HashMap;
import java.util.Map;

/**
 * Represents the context of an execution for replay and debugging.
 * Contains all variables, state, and intermediate results from execution steps.
 */
public class ExecutionContext {

    private String executionId;
    private String sessionId;
    private String tenantId;
    private String userId;
    private Map<String, Object> variables;
    private Map<String, Object> stepResults;
    private int currentStepNumber;
    private String lastErrorMessage;

    public ExecutionContext(String executionId, String sessionId, String tenantId, String userId) {
        this.executionId = executionId;
        this.sessionId = sessionId;
        this.tenantId = tenantId;
        this.userId = userId;
        this.variables = new HashMap<>();
        this.stepResults = new HashMap<>();
        this.currentStepNumber = 0;
    }

    public void setVariable(String name, Object value) {
        this.variables.put(name, value);
    }

    public Object getVariable(String name) {
        return this.variables.get(name);
    }

    public void recordStepResult(int stepNumber, String stepName, Object result) {
        this.stepResults.put(stepNumber + "_" + stepName, result);
        this.currentStepNumber = stepNumber;
    }

    public Object getStepResult(int stepNumber, String stepName) {
        return this.stepResults.get(stepNumber + "_" + stepName);
    }

    public String getExecutionId() {
        return executionId;
    }

    public String getSessionId() {
        return sessionId;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getUserId() {
        return userId;
    }

    public Map<String, Object> getVariables() {
        return variables;
    }

    public Map<String, Object> getStepResults() {
        return stepResults;
    }

    public int getCurrentStepNumber() {
        return currentStepNumber;
    }

    public void setLastErrorMessage(String errorMessage) {
        this.lastErrorMessage = errorMessage;
    }

    public String getLastErrorMessage() {
        return lastErrorMessage;
    }
}
