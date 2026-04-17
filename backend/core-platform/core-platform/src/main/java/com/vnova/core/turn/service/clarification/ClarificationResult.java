package com.vnova.core.turn.service.clarification;

import java.util.UUID;

/**
 * Result of a clarification request - the user's clarification response.
 */
public class ClarificationResult {

    private final UUID clarificationId;
    private final String userSelection;
    private final long completedAtMs;
    private final long durationMs;
    private final boolean resolved;

    public ClarificationResult(
            UUID clarificationId,
            String userSelection,
            long completedAtMs,
            long durationMs,
            boolean resolved
    ) {
        this.clarificationId = clarificationId;
        this.userSelection = userSelection;
        this.completedAtMs = completedAtMs;
        this.durationMs = durationMs;
        this.resolved = resolved;
    }

    public UUID getClarificationId() {
        return clarificationId;
    }

    public String getUserSelection() {
        return userSelection;
    }

    public long getCompletedAtMs() {
        return completedAtMs;
    }

    public long getDurationMs() {
        return durationMs;
    }

    public boolean isResolved() {
        return resolved;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private UUID clarificationId;
        private String userSelection;
        private long completedAtMs;
        private long durationMs;
        private boolean resolved;

        public Builder clarificationId(UUID clarificationId) {
            this.clarificationId = clarificationId;
            return this;
        }

        public Builder userSelection(String userSelection) {
            this.userSelection = userSelection;
            return this;
        }

        public Builder completedAtMs(long completedAtMs) {
            this.completedAtMs = completedAtMs;
            return this;
        }

        public Builder durationMs(long durationMs) {
            this.durationMs = durationMs;
            return this;
        }

        public Builder resolved(boolean resolved) {
            this.resolved = resolved;
            return this;
        }

        public ClarificationResult build() {
            return new ClarificationResult(
                    clarificationId,
                    userSelection,
                    completedAtMs,
                    durationMs,
                    resolved
            );
        }
    }
}
