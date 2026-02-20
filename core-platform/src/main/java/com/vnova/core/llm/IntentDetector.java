package com.vnova.core.llm;

import org.springframework.stereotype.Component;

/**
 * Utility LLM component for detecting user intent from raw text.
 */
@Component
public class IntentDetector {

    /**
     * Detect the user's high-level intent from their message.
     * This is a lightweight utility — heavy reasoning is in ai-platform.
     */
    public String detectIntent(String userMessage) {
        // TODO: Integrate with a lightweight LLM or rule engine
        return "GENERAL";
    }
}
