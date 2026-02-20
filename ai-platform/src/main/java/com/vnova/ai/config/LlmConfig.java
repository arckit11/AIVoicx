package com.vnova.ai.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration for LLM provider settings.
 */
@Configuration
public class LlmConfig {

    @Value("${vnova.llm.api-key:}")
    private String apiKey;

    @Value("${vnova.llm.model:gemini-pro}")
    private String model;

    @Value("${vnova.llm.max-tokens:2048}")
    private int maxTokens;

    @Value("${vnova.llm.temperature:0.7}")
    private double temperature;

    public String getApiKey() { return apiKey; }
    public String getModel() { return model; }
    public int getMaxTokens() { return maxTokens; }
    public double getTemperature() { return temperature; }
}
