package com.vnova.core.turn.service.clarification;

import java.util.UUID;

/**
 * Represents a clarification request sent to the user.
 */
public class ClarificationRequest {

    private final UUID clarificationId;
    private final UUID userId;
    private final String ambiguityDescription;
    private final String clarificationPrompt;
    private final String[] suggestedOptions;
    private final long createdAtMs;
    private final long timeoutMs;

    public ClarificationRequest(
            UUID clarificationId,
            UUID userId,
            String ambiguityDescription,
            String clarificationPrompt,
            String[] suggestedOptions,
            long timeoutMs
    ) {
        this.clarificationId = clarificationId;
        this.userId = userId;
        this.ambiguityDescription = ambiguityDescription;
        this.clarificationPrompt = clarificationPrompt;
        this.suggestedOptions = suggestedOptions;
        this.timeoutMs = timeoutMs;
        this.createdAtMs = System.currentTimeMillis();
    }

    public UUID getClarificationId() {
        return clarificationId;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getAmbiguityDescription() {
        return ambiguityDescription;
    }

    public String getClarificationPrompt() {
        return clarificationPrompt;
    }

    public String[] getSuggestedOptions() {
        return suggestedOptions;
    }

    public long getCreatedAtMs() {
        return createdAtMs;
    }

    public long getTimeoutMs() {
        return timeoutMs;
    }

    /**
     * Check if this clarification request has expired.
     */
    public boolean isExpired() {
        return System.currentTimeMillis() - createdAtMs > timeoutMs;
    }

    /**
     * Get remaining time until timeout.
     */
    public long getRemainingTimeMs() {
        long elapsed = System.currentTimeMillis() - createdAtMs;
        long remaining = timeoutMs - elapsed;
        return Math.max(0, remaining);
    }
}
