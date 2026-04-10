package com.vnova.core.turn.service.preferences;

import java.util.UUID;

/**
 * User speech and voice output preferences.
 * Controls how the system communicates with the user via voice.
 */
public class UserSpeechPreferences {

    private UUID userId;

    // Master controls
    private boolean speechEnabled;
    private SpeechMode mode;  // VOICE_ONLY, TEXT_ONLY, HYBRID

    // Voice characteristics
    private float volume;              // 0.0-1.0
    private float speakingRate;        // 0.5-2.0x
    private String tone;               // FORMAL, CASUAL, FRIENDLY
    private String accentPreference;   // en-US, en-GB, etc.

    // Feature toggles
    private boolean requireConfirmations;
    private boolean askClarifications;
    private boolean summarizeListings;
    private int maxItemsFullList;      // before summarizing

    // Accessibility
    private boolean captionsEnabled;
    private boolean textAlternativeEnabled;
    private Verbosity verbosity;       // COMPACT, NORMAL, VERBOSE

    public UserSpeechPreferences() {}

    public UserSpeechPreferences(UUID userId) {
        this.userId = userId;
        // Defaults
        this.speechEnabled = true;
        this.mode = SpeechMode.HYBRID;
        this.volume = 1.0f;
        this.speakingRate = 1.0f;
        this.tone = "CASUAL";
        this.accentPreference = "en-US";
        this.requireConfirmations = true;
        this.askClarifications = true;
        this.summarizeListings = true;
        this.maxItemsFullList = 5;
        this.captionsEnabled = false;
        this.textAlternativeEnabled = true;
        this.verbosity = Verbosity.NORMAL;
    }

    public enum SpeechMode {
        VOICE_ONLY,   // All responses via voice
        TEXT_ONLY,    // All responses via text
        HYBRID        // Mix based on context
    }

    public enum Verbosity {
        COMPACT,      // Minimal speech, key points only
        NORMAL,       // Standard conversation
        VERBOSE       // Detailed explanations
    }

    // Getters and Setters
    public UUID getUserId() {
        return userId;
    }

    public void setUserId(UUID userId) {
        this.userId = userId;
    }

    public boolean isSpeechEnabled() {
        return speechEnabled;
    }

    public void setSpeechEnabled(boolean speechEnabled) {
        this.speechEnabled = speechEnabled;
    }

    public SpeechMode getMode() {
        return mode;
    }

    public void setMode(SpeechMode mode) {
        this.mode = mode;
    }

    public float getVolume() {
        return volume;
    }

    public void setVolume(float volume) {
        this.volume = Math.max(0.0f, Math.min(1.0f, volume));
    }

    public float getSpeakingRate() {
        return speakingRate;
    }

    public void setSpeakingRate(float speakingRate) {
        this.speakingRate = Math.max(0.5f, Math.min(2.0f, speakingRate));
    }

    public String getTone() {
        return tone;
    }

    public void setTone(String tone) {
        this.tone = tone;
    }

    public String getAccentPreference() {
        return accentPreference;
    }

    public void setAccentPreference(String accentPreference) {
        this.accentPreference = accentPreference;
    }

    public boolean isRequireConfirmations() {
        return requireConfirmations;
    }

    public void setRequireConfirmations(boolean requireConfirmations) {
        this.requireConfirmations = requireConfirmations;
    }

    public boolean isAskClarifications() {
        return askClarifications;
    }

    public void setAskClarifications(boolean askClarifications) {
        this.askClarifications = askClarifications;
    }

    public boolean isSummarizeListings() {
        return summarizeListings;
    }

    public void setSummarizeListings(boolean summarizeListings) {
        this.summarizeListings = summarizeListings;
    }

    public int getMaxItemsFullList() {
        return maxItemsFullList;
    }

    public void setMaxItemsFullList(int maxItemsFullList) {
        this.maxItemsFullList = Math.max(1, maxItemsFullList);
    }

    public boolean isCaptionsEnabled() {
        return captionsEnabled;
    }

    public void setCaptionsEnabled(boolean captionsEnabled) {
        this.captionsEnabled = captionsEnabled;
    }

    public boolean isTextAlternativeEnabled() {
        return textAlternativeEnabled;
    }

    public void setTextAlternativeEnabled(boolean textAlternativeEnabled) {
        this.textAlternativeEnabled = textAlternativeEnabled;
    }

    public Verbosity getVerbosity() {
        return verbosity;
    }

    public void setVerbosity(Verbosity verbosity) {
        this.verbosity = verbosity;
    }

    /**
     * Should speech be synthesized based on mode and preferences?
     */
    public boolean shouldSynthesizeSpeech() {
        return speechEnabled && (mode == SpeechMode.VOICE_ONLY || mode == SpeechMode.HYBRID);
    }

    /**
     * Should text response be provided?
     */
    public boolean shouldProvideText() {
        return mode == SpeechMode.TEXT_ONLY || mode == SpeechMode.HYBRID;
    }
}
