package com.vnova.core.turn.service.confirmation;

import java.util.UUID;

/**
 * Result of a confirmation request - what the user decided.
 */
public class ConfirmationResult {

    private final UUID confirmationId;
    private final boolean approved;
    private final long completedAtMs;
    private final long durationMs;
    private final String userResponse;

    public ConfirmationResult(
            UUID confirmationId,
            boolean approved,
            long completedAtMs,
            long durationMs,
            String userResponse
    ) {
        this.confirmationId = confirmationId;
        this.approved = approved;
        this.completedAtMs = completedAtMs;
        this.durationMs = durationMs;
        this.userResponse = userResponse;
    }

    public UUID getConfirmationId() {
        return confirmationId;
    }

    public boolean isApproved() {
        return approved;
    }

    public long getCompletedAtMs() {
        return completedAtMs;
    }

    public long getDurationMs() {
        return durationMs;
    }

    public String getUserResponse() {
        return userResponse;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private UUID confirmationId;
        private boolean approved;
        private long completedAtMs;
        private long durationMs;
        private String userResponse;

        public Builder confirmationId(UUID confirmationId) {
            this.confirmationId = confirmationId;
            return this;
        }

        public Builder approved(boolean approved) {
            this.approved = approved;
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

        public Builder userResponse(String userResponse) {
            this.userResponse = userResponse;
            return this;
        }

        public ConfirmationResult build() {
            return new ConfirmationResult(
                    confirmationId,
                    approved,
                    completedAtMs,
                    durationMs,
                    userResponse
            );
        }
    }
}
