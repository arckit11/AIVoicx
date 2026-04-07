package com.vnova.ai.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * Validated configuration properties for the LLM subsystem.
 * No defaults are provided for the API key to ensure fail-fast behavior.
 */
@ConfigurationProperties(prefix = "vnova.llm")
@Validated
public class LlmProperties {

    @NotBlank(message = "vnova.llm.api-key must be provided")
    private String apiKey;

    @NotBlank(message = "vnova.llm.model must be provided")
    private String model;

    @NotNull(message = "vnova.llm.max-tokens must be provided")
    @Positive(message = "vnova.llm.max-tokens must be positive")
    private Integer maxTokens;

    @NotNull(message = "vnova.llm.temperature must be provided")
    private Double temperature;

    @NotNull(message = "vnova.llm.deterministic must be provided")
private Boolean deterministic;

    // Nested Gemini properties
    private GeminiProperties gemini = new GeminiProperties();
    /**
     * Maximum time (in milliseconds) to wait for an LLM provider response.
     * <p>
     * Applies to both synchronous and asynchronous calls.
     * When exceeded, the request is cancelled and a timeout exception is thrown.
     * </p>
     * <p>
     * Default: 30000 (30 seconds).
     * </p>
     */
    @NotNull(message = "vnova.llm.request-timeout-ms must be provided")
    @Positive(message = "vnova.llm.request-timeout-ms must be positive")
    private Long requestTimeoutMs = 30_000L;

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public Integer getMaxTokens() {
        return maxTokens;
    }

    public void setMaxTokens(Integer maxTokens) {
        this.maxTokens = maxTokens;
    }

    public Double getTemperature() {
        return temperature;
    }

    public void setTemperature(Double temperature) {
        this.temperature = temperature;
    }

    public Boolean getDeterministic() {
    return deterministic;
}

public void setDeterministic(Boolean deterministic) {
    this.deterministic = deterministic;
}

    public GeminiProperties getGemini() {
        return gemini;
    }

    public void setGemini(GeminiProperties gemini) {
        this.gemini = gemini;
    }
    public Long getRequestTimeoutMs() {
        return requestTimeoutMs;
    }


    public void setRequestTimeoutMs(Long requestTimeoutMs) {
        this.requestTimeoutMs = requestTimeoutMs;
    }

    @Override
    public String toString() {
        return "LlmProperties{" +
                "apiKey='******', " +
                "model='" + model + '\'' +
                ", maxTokens=" + maxTokens +
                ", temperature=" + temperature +
                ", deterministic=" + deterministic +
                ", gemini=" + gemini +
                ", requestTimeoutMs=" + requestTimeoutMs +
                '}';
    }

    // Nested class for Gemini-specific configuration
    public static class GeminiProperties {

        @NotBlank(message = "vnova.llm.gemini.api-key must be provided")
        private String apiKey;

        public String getApiKey() {
            return apiKey;
        }

        public void setApiKey(String apiKey) {
            this.apiKey = apiKey;
        }

        @Override
        public String toString() {
            return "GeminiProperties{" +
                    "apiKey='******'" +
                    '}';
        }
    }
}