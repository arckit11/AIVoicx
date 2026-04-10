package com.vnova.core.turn.service.speech.output;

/**
 * Enum representing different speech output strategies.
 * Determines whether and how the response should be synthesized to audio.
 */
public enum SpeechOutputDecision {
    /**
     * Synthesize the full response text as audio for complete context.
     * Use for: conversational responses, important information, user preferences
     */
    SYNTHESIZE_FULL,

    /**
     * Synthesize only a summary/key points (for long responses).
     * Use for: list results, search outcomes, status updates
     */
    SYNTHESIZE_SUMMARY,

    /**
     * Synthesize only confirmation prompts without response content.
     * Use for: yes/no confirmations, approval requests
     */
    VOICE_CONFIRM_ONLY,

    /**
     * Generate text response without audio synthesis.
     * Use for: rate-limited sessions, user preference, error states
     */
    TEXT_ONLY,

    /**
     * No audio output; background processing without user notification.
     * Use for: async processing, background tasks
     */
    SILENT_PROCESS;

    /**
     * Whether this decision requires TTS synthesis.
     */
    public boolean requiresSynthesis() {
        return this == SYNTHESIZE_FULL || this == SYNTHESIZE_SUMMARY || this == VOICE_CONFIRM_ONLY;
    }
}
