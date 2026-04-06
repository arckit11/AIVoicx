package com.vnova.core.agent;

/**
 * Raised when a platform-managed agent exceeds the configured execution timeout.
 */
public class AgentExecutionTimeoutException extends RuntimeException {

    public AgentExecutionTimeoutException(String agentId, String operation, long timeoutMs, Throwable cause) {
        super("Agent '" + agentId + "' timed out after " + timeoutMs
                + " ms while executing " + operation, cause);
    }
}
