package com.vnova.ai.config;

import org.springframework.context.annotation.Configuration;

/**
 * Configuration for LLM provider settings.
 * Routed through validated LlmProperties to eliminate @Value bypass.
 */
@Configuration
public class LlmConfig {

    private final LlmProperties llmProperties;

    public LlmConfig(LlmProperties llmProperties) {
        this.llmProperties = llmProperties;
    }

    public String getApiKey() {
        return llmProperties.getApiKey();
    }

    public String getModel() {
        return llmProperties.getModel();
    }

    public int getMaxTokens() {
        return llmProperties.getMaxTokens();
    }

    public double getTemperature() {
        return llmProperties.getTemperature();
    }
}
