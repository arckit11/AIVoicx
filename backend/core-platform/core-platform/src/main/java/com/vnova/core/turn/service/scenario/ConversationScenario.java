package com.vnova.core.turn.service.scenario;

import java.util.HashMap;
import java.util.Map;

/**
 * Enum representing different conversation scenarios.
 * Each has specific speech output strategy.
 */
public enum ConversationScenario {
    QUICK_QUERY(
        "Quick informational query",
        SpeechStrategy.SYNTHESIZE_SUMMARY,
        5000,        //max duration
        false,       // no confirmation
        false
    ),
    CRITICAL_ACTION(
        "Critical action (delete, payment)",
        SpeechStrategy.VOICE_CONFIRM_ONLY,
        15000,
        true,        // yes confirmation
        true
    ),
    AMBIGUOUS_REQUEST(
        "User input is ambiguous",
        SpeechStrategy.VOICE_CONFIRM_ONLY,
        15000,
        false,
        true
    ),
    MULTI_TURN_CONVERSATION(
        "Multi-turn conversation",
        SpeechStrategy.SYNTHESIZE_FULL,
        10000,
        false,
        true
    ),
    LIST_RESULTS(
        "Reading a list of items",
        SpeechStrategy.SYNTHESIZE_SUMMARY,
        8000,
        false,
        false
    ),
    ERROR_STATE(
        "Error occurred",
        SpeechStrategy.VOICE_CONFIRM_ONLY,
        5000,
        false,
        false
    ),
    BACKGROUND_PROCESS(
        "Background processing",
        SpeechStrategy.SILENT_PROCESS,
        0,
        false,
        false
    );

    private final String description;
    private final SpeechStrategy strategy;
    private final int maxDurationMs;
    private final boolean requiresConfirmation;
    private final boolean contextAware;

    ConversationScenario(
            String description,
            SpeechStrategy strategy,
            int maxDurationMs,
            boolean requiresConfirmation,
            boolean contextAware
    ) {
        this.description = description;
        this.strategy = strategy;
        this.maxDurationMs = maxDurationMs;
        this.requiresConfirmation = requiresConfirmation;
        this.contextAware = contextAware;
    }

    public String getDescription() {
        return description;
    }

    public SpeechStrategy getStrategy() {
        return strategy;
    }

    public int getMaxDurationMs() {
        return maxDurationMs;
    }

    public boolean isRequiresConfirmation() {
        return requiresConfirmation;
    }

    public boolean isContextAware() {
        return contextAware;
    }

    public enum SpeechStrategy {
        SYNTHESIZE_FULL,
        SYNTHESIZE_SUMMARY,
        VOICE_CONFIRM_ONLY,
        TEXT_ONLY,
        SILENT_PROCESS
    }
}
