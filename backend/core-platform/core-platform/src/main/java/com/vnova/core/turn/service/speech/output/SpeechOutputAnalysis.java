package com.vnova.core.turn.service.speech.output;

import java.util.Set;

/**
 * Analysis result for a speech output decision.
 * Captures the decision, reasoning, and metadata for logging/observability.
 */
public class SpeechOutputAnalysis {

    private final SpeechOutputDecision decision;
    private final Set<String> reasons;
    private final String reasonText;
    private final long analysisTimeMs;
    private final boolean contextAware;
    private final boolean userPreferenceApplied;

    public SpeechOutputAnalysis(
            SpeechOutputDecision decision,
            Set<String> reasons,
            String reasonText,
            long analysisTimeMs,
            boolean contextAware,
            boolean userPreferenceApplied
    ) {
        this.decision = decision;
        this.reasons = reasons;
        this.reasonText = reasonText;
        this.analysisTimeMs = analysisTimeMs;
        this.contextAware = contextAware;
        this.userPreferenceApplied = userPreferenceApplied;
    }

    public SpeechOutputDecision getDecision() {
        return decision;
    }

    public Set<String> getReasons() {
        return reasons;
    }

    public String getReasonText() {
        return reasonText;
    }

    public long getAnalysisTimeMs() {
        return analysisTimeMs;
    }

    public boolean isContextAware() {
        return contextAware;
    }

    public boolean isUserPreferenceApplied() {
        return userPreferenceApplied;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private SpeechOutputDecision decision;
        private Set<String> reasons;
        private String reasonText;
        private long analysisTimeMs;
        private boolean contextAware;
        private boolean userPreferenceApplied;

        public Builder decision(SpeechOutputDecision decision) {
            this.decision = decision;
            return this;
        }

        public Builder reasons(Set<String> reasons) {
            this.reasons = reasons;
            return this;
        }

        public Builder reasonText(String reasonText) {
            this.reasonText = reasonText;
            return this;
        }

        public Builder analysisTimeMs(long analysisTimeMs) {
            this.analysisTimeMs = analysisTimeMs;
            return this;
        }

        public Builder contextAware(boolean contextAware) {
            this.contextAware = contextAware;
            return this;
        }

        public Builder userPreferenceApplied(boolean userPreferenceApplied) {
            this.userPreferenceApplied = userPreferenceApplied;
            return this;
        }

        public SpeechOutputAnalysis build() {
            return new SpeechOutputAnalysis(
                    decision,
                    reasons,
                    reasonText,
                    analysisTimeMs,
                    contextAware,
                    userPreferenceApplied
            );
        }
    }
}
