package com.vnova.core.llm;

import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Utility LLM component for extracting named entities from text.
 */
@Component
public class EntityExtractor {

    /**
     * Extract structured entities from a user message.
     */
    public Map<String, String> extractEntities(String userMessage) {
        // TODO: Integrate with NER model or rules
        return Map.of();
    }
}
