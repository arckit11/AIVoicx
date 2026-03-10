package com.vnova.ai.llm.provider.gemini;

import com.vnova.ai.config.LlmProperties;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Component
public class GeminiApiClient {

    private final RestClient restClient;
    private final LlmProperties llmProperties;
    private final String apiKey;

    public GeminiApiClient(
            RestClient.Builder builder,
            LlmProperties llmProperties,
            @Value("${vnova.llm.base-url:https://generativelanguage.googleapis.com}") String baseUrl
    ) {
        this.restClient = builder.baseUrl(baseUrl).build();
        this.llmProperties = llmProperties;
        this.apiKey = llmProperties.getApiKey();
    }

    public GeminiDtos.GeminiGenerateResponse generateContent(String model, String prompt) {
        Map<String, Object> payload = Map.of(
                "contents", List.of(
                        Map.of("parts", List.of(Map.of("text", prompt)))
                ),
                "generationConfig", Map.of(
                        "maxOutputTokens", llmProperties.getMaxTokens(),
                        "temperature", llmProperties.getTemperature()
                )
        );

        return restClient.post()
                .uri("/v1beta/models/{model}:generateContent?key={apiKey}", model, apiKey)
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .body(payload)
                .retrieve()
                .body(GeminiDtos.GeminiGenerateResponse.class);
    }
}

