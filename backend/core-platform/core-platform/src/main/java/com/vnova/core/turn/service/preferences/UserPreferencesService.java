package com.vnova.core.turn.service.preferences;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import reactor.core.publisher.Mono;

/**
 * Service for managing and applying user speech preferences.
 * Provides access to user preferences and applies them to speech output decisions.
 */
@Service
public class UserPreferencesService {

    private static final Logger log = LoggerFactory.getLogger(UserPreferencesService.class);

    // In-memory cache (TODO: Replace with database in production)
    private final ConcurrentHashMap<UUID, UserSpeechPreferences> preferencesCache = new ConcurrentHashMap<>();

    /**
     * Load user preferences, using defaults if not found.
     *
     * @param userId the user ID
     * @return Mono containing the user's preferences
     */
    public Mono<UserSpeechPreferences> loadPreferences(UUID userId) {
        return Mono.fromCallable(() -> {
            UserSpeechPreferences prefs = preferencesCache.getOrDefault(userId, null);
            if (prefs == null) {
                prefs = new UserSpeechPreferences(userId);
                log.debug("Using default preferences for user | userId={}", userId);
            } else {
                log.debug("Loaded preferences for user | userId={}", userId);
            }
            return prefs;
        });
    }

    /**
     * Save user preferences.
     *
     * @param preferences the preferences to save
     * @return Mono completing when save is complete
     */
    public Mono<Void> savePreferences(UserSpeechPreferences preferences) {
        return Mono.fromRunnable(() -> {
            preferencesCache.put(preferences.getUserId(), preferences);
            log.info("Preferences saved | userId={} | mode={} | speechEnabled={}",
                    preferences.getUserId(),
                    preferences.getMode(),
                    preferences.isSpeechEnabled());
        });
    }

    /**
     * Update specific preference for a user.
     *
     * @param userId the user ID
     * @param preferenceKey the preference key (e.g., "speechEnabled", "mode")
     * @param value the new value
     * @return Mono completing when update is complete
     */
    public Mono<Void> updatePreference(UUID userId, String preferenceKey, Object value) {
        return loadPreferences(userId).flatMap(prefs -> Mono.fromRunnable(() -> {
            switch (preferenceKey.toLowerCase()) {
                case "speechenabled" -> prefs.setSpeechEnabled((boolean) value);
                case "mode" -> prefs.setMode(UserSpeechPreferences.SpeechMode.valueOf(value.toString()));
                case "volume" -> prefs.setVolume(((Number) value).floatValue());
                case "speakingrate" -> prefs.setSpeakingRate(((Number) value).floatValue());
                case "tone" -> prefs.setTone((String) value);
                case "accentpreference" -> prefs.setAccentPreference((String) value);
                case "requireconfirmations" -> prefs.setRequireConfirmations((boolean) value);
                case "askclarifications" -> prefs.setAskClarifications((boolean) value);
                case "summarizelistings" -> prefs.setSummarizeListings((boolean) value);
                case "maxitemsfulllist" -> prefs.setMaxItemsFullList(((Number) value).intValue());
                case "captionsenabled" -> prefs.setCaptionsEnabled((boolean) value);
                case "textalternativeenabled" -> prefs.setTextAlternativeEnabled((boolean) value);
                case "verbosity" -> prefs.setVerbosity(UserSpeechPreferences.Verbosity.valueOf(value.toString()));
                default -> log.warn("Unknown preference key: {}", preferenceKey);
            }
            preferencesCache.put(userId, prefs);
            log.info("Preference updated | userId={} | key={} | value={}", userId, preferenceKey, value);
        }));
    }

    /**
     * Check if user prefers voice output.
     *
     * @param userId the user ID
     * @return Mono with true if user wants voice output
     */
    public Mono<Boolean> shouldUseSpeech(UUID userId) {
        return loadPreferences(userId).map(UserSpeechPreferences::shouldSynthesizeSpeech);
    }

    /**
     * Check if user prefers text output.
     *
     * @param userId the user ID
     * @return Mono with true if user wants text output
     */
    public Mono<Boolean> shouldUseText(UUID userId) {
        return loadPreferences(userId).map(UserSpeechPreferences::shouldProvideText);
    }

    /**
     * Get user's verbosity preference.
     *
     * @param userId the user ID
     * @return Mono with the user's verbosity preference
     */
    public Mono<UserSpeechPreferences.Verbosity> getVerbosity(UUID userId) {
        return loadPreferences(userId).map(UserSpeechPreferences::getVerbosity);
    }

    /**
     * Get user's speaking rate preference.
     *
     * @param userId the user ID
     * @return Mono with the user's speaking rate
     */
    public Mono<Float> getSpeakingRate(UUID userId) {
        return loadPreferences(userId).map(UserSpeechPreferences::getSpeakingRate);
    }

    /**
     * Check if user wants confirmations for actions.
     *
     * @param userId the user ID
     * @return Mono with true if confirmations should be required
     */
    public Mono<Boolean> requiresConfirmations(UUID userId) {
        return loadPreferences(userId).map(UserSpeechPreferences::isRequireConfirmations);
    }

    /**
     * Check if user wants clarification prompts.
     *
     * @param userId the user ID
     * @return Mono with true if clarifications should be asked
     */
    public Mono<Boolean> shouldAskClarifications(UUID userId) {
        return loadPreferences(userId).map(UserSpeechPreferences::isAskClarifications);
    }
}
