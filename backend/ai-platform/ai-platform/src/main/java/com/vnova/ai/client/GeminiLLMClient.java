package com.vnova.ai.client;

import com.vnova.ai.error.LLMException;
import com.vnova.ai.error.LLMTimeoutException;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Gemini implementation of the {@link LLMClient}.
 * Connects to the Gemini API to send prompts and receive responses.
 */
public class GeminiLLMClient implements LLMClient {

    private static final Logger logger = Logger.getLogger(GeminiLLMClient.class.getName());
    private static final String DEFAULT_GEMINI_URL = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent";

    private final String apiKey;
    private final String apiUrl;
    private final Duration timeout;
    private final HttpClient httpClient;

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
    }

    @Override
    public LLMResponse sendPrompt(String prompt) {
        try {
            // Very basic JSON payload for Gemini API
            String jsonPayload = String.format("{\"contents\":[{\"parts\":[{\"text\":\"%s\"}]}]}", escapeJson(prompt));

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(apiUrl + "?key=" + apiKey))
                    .header("Content-Type", "application/json")
                    .timeout(timeout)
                    .POST(HttpRequest.BodyPublishers.ofString(jsonPayload))
                    .build();

            // Using Java 11 HttpClient for synchronous call
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() >= 400) {
                logger.severe("Error from Gemini API: " + response.body());
                throw com.vnova.ai.error.LLMProviderException.of(
                        "gemini",
                        "gemini-2.5-flash",
                        null,
                        "Gemini API error. Status: " + response.statusCode() + " Body: " + response.body(),
                        null);
            }

            if (response.body() == null || response.body().isBlank()) {
                logger.severe("Empty response received from Gemini API");
                throw com.vnova.ai.error.LLMResponseParseException.of(
                        "gemini",
                        "gemini-2.5-flash",
                        null,
                        "Provider returned an empty response body",
                        null);
            }

            // Return a structured response. Usually, we would parse the JSON here.
            // Using placeholder parsing logic for demonstration.
            return LLMResponse.builder()
                    .content(extractContentFromGeminiResponse(response.body()))
                    .model("gemini-2.5-flash")
                    .provider(providerName())
                    .timestamp(Instant.now())
                    .metadata(Map.of("raw_response", response.body()))
                    .build();

        } catch (java.net.http.HttpTimeoutException e) {
            logger.severe("Timeout connecting to Gemini API");
            throw LLMTimeoutException.of("gemini", "gemini-2.5-flash", null, timeout, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new LLMException(com.vnova.ai.error.LLMErrorType.NETWORK_ERROR, "gemini", "gemini-2.5-flash", null,
                    "Request to Gemini API was interrupted", e);
        } catch (java.io.IOException e) {
            logger.severe("Network failure communicating with Gemini API: " + e.getMessage());
            throw new LLMException(com.vnova.ai.error.LLMErrorType.NETWORK_ERROR, "gemini", "gemini-2.5-flash", null,
                    "Network failure calling Gemini API", e);
        } catch (LLMException e) {
            throw e; // Already wrapped correctly
        } catch (Exception e) {
            logger.severe("Unexpected error calling Gemini API: " + e.getMessage());
            throw new LLMException(com.vnova.ai.error.LLMErrorType.PROVIDER_ERROR, "gemini", "gemini-2.5-flash", null,
                    "Failed to send prompt to Gemini API", e);
        }
    }

    @Override
    public Mono<LLMResponse> invoke(LLMRequest request) {
        return Mono.fromCallable(() -> {
            // For now, extract the prompt from LLMRequest and reuse the synchronous method.
            // In a real implementation, you'd convert LLMRequest to a full Gemini request
            // format.
            if (request.messages().isEmpty()) {
                throw new IllegalArgumentException("LLMRequest cannot be empty");
            }
            String text = request.messages().get(request.messages().size() - 1).content();
            return sendPrompt(text);
        });
    }

    @Override
    public String providerName() {
        return "gemini";
    }

    /**
     * Simple placeholder for extracting content from Gemini API JSON response.
     * In a real system, you would use Jackson or Gson.
     */
    private String extractContentFromGeminiResponse(String responseBody) {
        // Minimal fallback/placeholder for processing the content
        return "Parsed Gemini Response: " + responseBody.substring(0, Math.min(responseBody.length(), 100)) + "...";
    }

    /**
     * Simple JSON escape for the placeholder prompt payload.
     */
    private String escapeJson(String input) {
        if (input == null)
            return "";
        return input.replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "");
    }
}
