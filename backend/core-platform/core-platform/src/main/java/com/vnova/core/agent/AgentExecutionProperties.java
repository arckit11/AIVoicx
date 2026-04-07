package com.vnova.core.agent;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Configuration for platform-managed agent execution.
 */
@Component
@ConfigurationProperties(prefix = "vnova.agent")
public class AgentExecutionProperties {

    /**
     * Maximum time to wait for an agent handler to finish before cancelling it.
     */
    private long executionTimeoutMs = 10_000;

    public long getExecutionTimeoutMs() {
        return executionTimeoutMs;
    }

    public void setExecutionTimeoutMs(long executionTimeoutMs) {
        this.executionTimeoutMs = executionTimeoutMs;
    }
}
