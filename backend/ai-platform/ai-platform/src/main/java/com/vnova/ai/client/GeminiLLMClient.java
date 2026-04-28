package com.vnova.ai.client;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vnova.ai.error.LLMException;
import com.vnova.ai.error.LLMTimeoutException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.logging.Logger;
import reactor.core.publisher.Mono;

/**
 * Gemini implementation of the {@link LLMClient}.
 * Connects to the Gemini API to send prompts and receive responses.
 */
public class GeminiLLMClient implements LLMClient {

    private static final Logger logger = Logger.getLogger(GeminiLLMClient.class.getName());
    private static final String DEFAULT_GEMINI_URL =
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent";

    private final String apiKey;
    private final String apiUrl;
    private final Duration timeout;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public GeminiLLMClient(String apiKey) {
        this(apiKey, DEFAULT_GEMINI_URL, Duration.ofSeconds(30));
    }

    public GeminiLLMClient(String apiKey, String apiUrl, Duration timeout) {
        this.apiKey = apiKey;
        this.apiUrl = apiUrl;
        this.timeout = timeout;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(timeout)
                .build();
        this.objectMapper = new ObjectMapper();
    }

    @Override
    public LLMResponse sendPrompt(String prompt) {
        return LLMClient.super.sendPrompt(prompt);
    }

    @Override
    public Mono<LLMResponse> invoke(LLMRequest request) {
        return Mono.defer(() -> {
            if (request.messages().isEmpty()) {
                return Mono.error(new IllegalArgumentException("LLMRequest cannot be empty"));
            }

            String text = request.messages().get(request.messages().size() - 1).content();
            String jsonPayload;
            try {
                jsonPayload = objectMapper.writeValueAsString(Map.of(
                        "contents", java.util.List.of(Map.of(
                                "parts", java.util.List.of(Map.of("text", text == null ? "" : text))
                        ))
                ));
            } catch (JsonProcessingException ex) {
                return Mono.error(new LLMException(
                        com.vnova.ai.error.LLMErrorType.INVALID_RESPONSE,
                        "gemini",
                        "gemini-2.5-flash",
                        null,
                        "Failed to serialize Gemini request payload",
                        ex
                ));
            }

            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(URI.create(apiUrl + "?key=" + apiKey))
                    .header("Content-Type", "application/json")
                    .timeout(timeout)
                    .POST(HttpRequest.BodyPublishers.ofString(jsonPayload))
                    .build();

            CompletableFuture<HttpResponse<String>> future =
                    httpClient.sendAsync(httpRequest, HttpResponse.BodyHandlers.ofString());

            return Mono.fromFuture(future)
                    .map(this::toResponse)
                    .onErrorMap(this::mapError);
        });
    }

    @Override
    public String providerName() {
        return "gemini";
    }

    private LLMResponse toResponse(HttpResponse<String> response) {
        if (response.statusCode() >= 400) {
            logger.severe("Error from Gemini API: " + response.body());
            throw com.vnova.ai.error.LLMProviderException.of(
                    "gemini",
                    "gemini-2.5-flash",
                    null,
                    "Gemini API error. Status: " + response.statusCode() + " Body: " + response.body(),
                    null
            );
        }

        if (response.body() == null || response.body().isBlank()) {
            logger.severe("Empty response received from Gemini API");
            throw com.vnova.ai.error.LLMResponseParseException.of(
                    "gemini",
                    "gemini-2.5-flash",
                    null,
                    "Provider returned an empty response body",
                    null
            );
        }

        return LLMResponse.builder()
                .content(extractContentFromGeminiResponse(response.body()))
                .model("gemini-2.5-flash")
                .provider(providerName())
                .timestamp(Instant.now())
                .metadata(Map.of("raw_response", response.body()))
                .build();
    }

    private Throwable mapError(Throwable error) {
        Throwable cause = error instanceof CompletionException completion && completion.getCause() != null
                ? completion.getCause()
                : error;

        if (cause instanceof java.net.http.HttpTimeoutException) {
            logger.severe("Timeout connecting to Gemini API");
            return LLMTimeoutException.of("gemini", "gemini-2.5-flash", null, timeout, cause);
        }
        if (cause instanceof java.io.IOException) {
            logger.severe("Network failure communicating with Gemini API: " + cause.getMessage());
            return new LLMException(
                    com.vnova.ai.error.LLMErrorType.NETWORK_ERROR,
                    "gemini",
                    "gemini-2.5-flash",
                    null,
                    "Network failure calling Gemini API",
                    cause
            );
        }
        if (cause instanceof LLMException llmException) {
            return llmException;
        }
        logger.severe("Unexpected error calling Gemini API: " + cause.getMessage());
        return new LLMException(
                com.vnova.ai.error.LLMErrorType.PROVIDER_ERROR,
                "gemini",
                "gemini-2.5-flash",
                null,
                "Failed to send prompt to Gemini API",
                cause
        );
    }

    /**
     * Simple placeholder for extracting content from Gemini API JSON response.
     * In a real system, you would use Jackson or Gson.
     */
    private String extractContentFromGeminiResponse(String responseBody) {
        return "Parsed Gemini Response: " + responseBody.substring(0, Math.min(responseBody.length(), 100)) + "...";
    }
}
