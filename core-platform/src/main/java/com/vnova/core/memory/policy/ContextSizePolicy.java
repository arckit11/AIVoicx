package com.vnova.core.memory.policy;

import org.springframework.stereotype.Component;

/**
 * Encapsulates the threshold logic for determining when session memory context
 * needs pruning or summarization based on token count limits.
 * <p>
 * Ensures the system operates within a safe token margin to avoid
 * exceeding the LLM's maximum context window.
 */
@Component
public class ContextSizePolicy {

    private final ContextSizePolicyProperties properties;

    public ContextSizePolicy(ContextSizePolicyProperties properties) {
        this.properties = properties;
    }

    /**
     * @return the maximum number of tokens allowed per session context.
     */
    public int getMaxTokensPerSession() {
        return properties.getMaxTokensPerSession();
    }

    /**
     * Calculates the safe margin threshold (in tokens) at which pruning should be
     * triggered.
     * 
     * @return token count threshold representing the safe boundary.
     */
    public int getSafeMarginTokenThreshold() {
        return (int) (properties.getMaxTokensPerSession() * (properties.getSafeMarginPercentage() / 100.0));
    }

    /**
     * Determines whether the current estimated token count exceeds the safe margin,
     * requiring the context to be pruned or summarized before the next LLM call.
     * 
     * @param currentTokenCount the current estimated tokens in the context.
     * @return true if pruning should be triggered, false otherwise.
     */
    public boolean needsPruning(int currentTokenCount) {
        return currentTokenCount >= getSafeMarginTokenThreshold();
    }

    /**
     * Calculates how many tokens need to be removed or summarized to bring
     * the context size back under the safe margin threshold.
     * 
     * @param currentTokenCount the current estimated tokens in the context.
     * @return number of tokens to prune. Returns 0 if no pruning is needed.
     */
    public int calculateTokensToPruneToSafeMargin(int currentTokenCount) {
        if (!needsPruning(currentTokenCount)) {
            return 0;
        }
        return currentTokenCount - getSafeMarginTokenThreshold() + 1;
    }
}
