package com.vnova.core.agent;

/**
 * Lifecycle states for platform-managed agent execution.
 */
public enum AgentExecutionState {
    INIT,
    RUNNING,
    COMPLETED,
    FAILED,
    TIMED_OUT
}
