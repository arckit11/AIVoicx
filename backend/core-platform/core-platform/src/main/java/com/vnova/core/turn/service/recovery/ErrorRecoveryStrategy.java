package com.vnova.core.turn.service.recovery;

import java.util.UUID;

/**
 * Configuration for error recovery strategy.
 */
public class ErrorRecoveryStrategy {

    private final UUID turnId;
    private final String originalText;
    private final Throwable originalError;
    private final int retryAttempt;
    private final long errorTimeMs;

    private ErrorRecoveryStrategy(
            UUID turnId,
            String originalText,
            Throwable originalError,
            int retryAttempt,
            long errorTimeMs
    ) {
        this.turnId = turnId;
        this.originalText = originalText;
        this.originalError = originalError;
        this.retryAttempt = retryAttempt;
        this.errorTimeMs = errorTimeMs;
    }

    public UUID getTurnId() {
        return turnId;
    }

    public String getOriginalText() {
        return originalText;
    }

    public Throwable getOriginalError() {
        return originalError;
    }

    public int getRetryAttempt() {
        return retryAttempt;
    }

    public long getErrorTimeMs() {
        return errorTimeMs;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private UUID turnId;
        private String originalText;
        private Throwable originalError;
        private int retryAttempt;
        private long errorTimeMs;

        public Builder turnId(UUID turnId) {
            this.turnId = turnId;
            return this;
        }

        public Builder originalText(String originalText) {
            this.originalText = originalText;
            return this;
        }

        public Builder originalError(Throwable originalError) {
            this.originalError = originalError;
            return this;
        }

        public Builder retryAttempt(int retryAttempt) {
            this.retryAttempt = retryAttempt;
            return this;
        }

        public Builder errorTimeMs(long errorTimeMs) {
            this.errorTimeMs = errorTimeMs;
            return this;
        }

        public ErrorRecoveryStrategy build() {
            return new ErrorRecoveryStrategy(
                    turnId,
                    originalText,
                    originalError,
                    retryAttempt,
                    errorTimeMs
            );
        }
    }
}
