package com.vnova.core.turn.service.naturalness;

/**
 * Metadata for controlling speech naturalness characteristics.
 */
public class SpeechNaturalnessMetadata {

    private Tone tone;              
    private SpeakingStyle style;    
    private float pauseAfterSentenceMs;  
    private float emphasisLevel;    
    private float naturalnessFactor; 

    // Enums
    public enum Tone {
        FORMAL("Formal and professional"),
        CASUAL("Casual and friendly"),
        FRIENDLY("Warm and helpful"),
        NEUTRAL("Neutral and objective");

        private final String description;

        Tone(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    public enum SpeakingStyle {
        NARRATIVE("Extended explanation"),
        DIALOGUE("Conversational back-and-forth"),
        INSTRUCTIONAL("Step-by-step instructions"),
        CONFIRMATION("Brief yes/no confirmation");

        private final String description;

        SpeakingStyle(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    public SpeechNaturalnessMetadata(
            Tone tone,
            SpeakingStyle style,
            float pauseAfterSentenceMs,
            float emphasisLevel,
            float naturalnessFactor
    ) {
        this.tone = tone;
        this.style = style;
        this.pauseAfterSentenceMs = pauseAfterSentenceMs;
        this.emphasisLevel = emphasisLevel;
        this.naturalnessFactor = Math.max(0.0f, Math.min(1.0f, naturalnessFactor));
    }

    // Getters and Setters
    public Tone getTone() {
        return tone;
    }

    public void setTone(Tone tone) {
        this.tone = tone;
    }

    public SpeakingStyle getStyle() {
        return style;
    }

    public void setStyle(SpeakingStyle style) {
        this.style = style;
    }

    public float getPauseAfterSentenceMs() {
        return pauseAfterSentenceMs;
    }

    public void setPauseAfterSentenceMs(float pauseAfterSentenceMs) {
        this.pauseAfterSentenceMs = Math.max(0, pauseAfterSentenceMs);
    }

    public float getEmphasisLevel() {
        return emphasisLevel;
    }

    public void setEmphasisLevel(float emphasisLevel) {
        this.emphasisLevel = Math.max(0.0f, Math.min(1.0f, emphasisLevel));
    }

    public float getNaturalnessFactor() {
        return naturalnessFactor;
    }

    public void setNaturalnessFactor(float naturalnessFactor) {
        this.naturalnessFactor = Math.max(0.0f, Math.min(1.0f, naturalnessFactor));
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private Tone tone = Tone.CASUAL;
        private SpeakingStyle style = SpeakingStyle.DIALOGUE;
        private float pauseAfterSentenceMs = 200;
        private float emphasisLevel = 0.5f;
        private float naturalnessFactor = 0.8f;

        public Builder tone(Tone tone) {
            this.tone = tone;
            return this;
        }

        public Builder style(SpeakingStyle style) {
            this.style = style;
            return this;
        }

        public Builder pauseAfterSentenceMs(float pauseMs) {
            this.pauseAfterSentenceMs = pauseMs;
            return this;
        }

        public Builder emphasisLevel(float level) {
            this.emphasisLevel = level;
            return this;
        }

        public Builder naturalnessFactor(float factor) {
            this.naturalnessFactor = factor;
            return this;
        }

        public SpeechNaturalnessMetadata build() {
            return new SpeechNaturalnessMetadata(
                    tone,
                    style,
                    pauseAfterSentenceMs,
                    emphasisLevel,
                    naturalnessFactor
            );
        }
    }
}
