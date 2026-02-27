package com.vnova.core.memory.policy;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Configuration properties for context size management.
 * Binds to {@code memory.context.policy} in the application configuration.
 */
@ConfigurationProperties(prefix = "memory.context.policy")
@Validated
public class ContextSizePolicyProperties {

    /**
     * Absolute maximum number of tokens allowed per session context
     * before risking LLM context limits.
     */
    @Min(value = 1, message = "max-tokens-per-session must be at least 1")
    private int maxTokensPerSession = 4000;

    /**
     * The percentage of maximum capacity at which context pruning
     * or summarization should be proactively triggered.
     * Prevents exceeding the token limit during a subsequent interaction.
     */
    @Min(value = 1, message = "safe-margin-percentage must be at least 1")
    @Max(value = 100, message = "safe-margin-percentage must be at most 100")
    private int safeMarginPercentage = 80;

    public int getMaxTokensPerSession() {
        return maxTokensPerSession;
    }

    public void setMaxTokensPerSession(int maxTokensPerSession) {
        this.maxTokensPerSession = maxTokensPerSession;
    }

    public int getSafeMarginPercentage() {
        return safeMarginPercentage;
    }

    public void setSafeMarginPercentage(int safeMarginPercentage) {
        this.safeMarginPercentage = safeMarginPercentage;
    }
}
