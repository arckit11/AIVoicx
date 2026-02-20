package com.vnova.ai.llm;

import org.springframework.stereotype.Component;

/**
 * Adapter that abstracts the underlying LLM provider.
 */
@Component
public class LlmAdapter {

    private final GeminiClient geminiClient;

    public LlmAdapter(GeminiClient geminiClient) {
        this.geminiClient = geminiClient;
    }

    /**
     * Call the configured LLM with the given prompt.
     */
    public String call(String prompt) {
        return geminiClient.generate(prompt);
    }
}
