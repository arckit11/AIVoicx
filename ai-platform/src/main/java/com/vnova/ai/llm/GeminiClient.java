package com.vnova.ai.llm;

import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Client for the Google Gemini API.
 */
@Component
public class GeminiClient {

    private final RestClient restClient;

    public GeminiClient(RestClient.Builder builder) {
        this.restClient = builder
                .baseUrl("https://generativelanguage.googleapis.com/v1beta")
                .build();
    }

    /**
     * Send a prompt to Gemini and return the raw text response.
     */
    public String generate(String prompt) {
        // TODO: Implement actual Gemini API call
        // POST /models/gemini-pro:generateContent
        return "{ \"message\": \"I can help you with that!\", \"actionType\": \"UNKNOWN\" }";
    }
}
