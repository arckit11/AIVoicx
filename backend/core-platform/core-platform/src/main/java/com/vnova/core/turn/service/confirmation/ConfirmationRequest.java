package com.vnova.core.turn.service.confirmation;

import java.util.UUID;

/**
 * Represents a confirmation request awaiting user response.
 */
public class ConfirmationRequest {

    private final UUID confirmationId;
    private final UUID userId;
    private final String actionDescription;
    private final CriticalityLevel criticality;
    private final String confirmationPrompt;
    private final long createdAtMs;
    private final long timeoutMs;

    public ConfirmationRequest(
            UUID confirmationId,
            UUID userId,
            String actionDescription,
            CriticalityLevel criticality,
            String confirmationPrompt,
            long timeoutMs
    ) {
        this.confirmationId = confirmationId;
        this.userId = userId;
        this.actionDescription = actionDescription;
        this.criticality = criticality;
        this.confirmationPrompt = confirmationPrompt;
        this.timeoutMs = timeoutMs;
        this.createdAtMs = System.currentTimeMillis();
    }

    public UUID getConfirmationId() {
        return confirmationId;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getActionDescription() {
        return actionDescription;
    }

    public CriticalityLevel getCriticality() {
        return criticality;
    }

    public String getConfirmationPrompt() {
        return confirmationPrompt;
    }

    public long getCreatedAtMs() {
        return createdAtMs;
    }

    public long getTimeoutMs() {
        return timeoutMs;
    }

    /**
     * Check if this confirmation request has expired.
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
