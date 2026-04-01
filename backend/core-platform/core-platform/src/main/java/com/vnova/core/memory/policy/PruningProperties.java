package com.vnova.core.memory.policy;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Externalized configuration for the context pruning subsystem.
 * Binds to {@code memory.pruning} in the application configuration.
 *
 * <p>
 * Environment variables can override any property, for example:
 * {@code MEMORY_PRUNING_MAX_TOKENS=8000}.
 *
 * <p>
 * <strong>Safeguards:</strong>
 * <ul>
 * <li>{@code max-tokens} is capped at {@value #MODEL_TOKEN_LIMIT} to prevent
 * exceeding the maximum LLM context window.</li>
 * <li>{@code trigger-percentage} is constrained to [{@value #MIN_TRIGGER_PCT},
 * {@value #MAX_TRIGGER_PCT}] — below 50 % wastes context capacity,
 * above 95 % leaves no buffer for the next interaction.</li>
 * </ul>
 *
 * <p>
 * Invalid configuration causes a <strong>fail-fast</strong> startup error via
 * {@code @Validated}.
 */
@ConfigurationProperties(prefix = "memory.pruning")
@Validated
public class PruningProperties {

    /** Hard ceiling aligned to the largest supported LLM context window. */
    public static final int MODEL_TOKEN_LIMIT = 128_000;

    /** Minimum trigger percentage — below this wastes usable context. */
    public static final int MIN_TRIGGER_PCT = 50;

    /** Maximum trigger percentage — above this leaves no safety buffer. */
    public static final int MAX_TRIGGER_PCT = 95;

    /**
     * Master switch for the pruning pipeline.
     * When {@code false}, no token evaluation or pruning is performed.
     */
    private boolean enabled = true;

    /**
     * Absolute maximum number of tokens allowed per session context
     * before risking LLM context limits.
     * Must be between 1 and {@value #MODEL_TOKEN_LIMIT}.
     */
    @Min(value = 1, message = "max-tokens must be at least 1")
    @Max(value = MODEL_TOKEN_LIMIT, message = "max-tokens must not exceed the model limit of " + MODEL_TOKEN_LIMIT)
    private int maxTokens = 4000;

    /**
     * The percentage (50–95) of maximum capacity at which context pruning
     * or summarization should be proactively triggered.
     * <ul>
     * <li>Below 50 % — too aggressive, wastes usable context capacity.</li>
     * <li>Above 95 % — too late, risks exceeding the limit on the next turn.</li>
     * </ul>
     */
    @Min(value = MIN_TRIGGER_PCT, message = "trigger-percentage must be at least " + MIN_TRIGGER_PCT)
    @Max(value = MAX_TRIGGER_PCT, message = "trigger-percentage must be at most " + MAX_TRIGGER_PCT)
    private int triggerPercentage = 80;

    /**
     * Maximum number of conversation turns to include in the prompt context.
     */
    private int maxContextTurns = 50;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public int getMaxTokens() {
        return maxTokens;
    }

    public void setMaxTokens(int maxTokens) {
        this.maxTokens = maxTokens;
    }

    public int getTriggerPercentage() {
        return triggerPercentage;
    }

    public void setTriggerPercentage(int triggerPercentage) {
        this.triggerPercentage = triggerPercentage;
    }

    public int getMaxContextTurns() {
        return maxContextTurns;
    }

    public void setMaxContextTurns(int maxContextTurns) {
        this.maxContextTurns = maxContextTurns;
    }
}
