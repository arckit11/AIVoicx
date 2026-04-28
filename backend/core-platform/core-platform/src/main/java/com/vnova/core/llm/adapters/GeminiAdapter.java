package com.vnova.core.llm.adapters;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.vnova.ai.config.LlmProperties;
import com.vnova.contracts.llm.LLMAdapter;
import com.vnova.contracts.llm.LLMException;
import com.vnova.contracts.llm.LLMProvider;
import com.vnova.contracts.llm.LLMRequest;
import com.vnova.contracts.llm.LLMResponse;

import reactor.core.Exceptions;
import reactor.core.publisher.Mono;

@Component
public class GeminiAdapter implements LLMAdapter {

    private static final Logger log = LoggerFactory.getLogger(GeminiAdapter.class);

    private final WebClient webClient;
    private final LlmProperties llmProperties;
    private final String baseUrl;

    public GeminiAdapter(
            WebClient.Builder hardenedWebClientBuilder,
            LlmProperties llmProperties,
            @Value("${vnova.llm.base-url:https://generativelanguage.googleapis.com}") String baseUrl) {
        this.webClient = Objects.requireNonNull(hardenedWebClientBuilder, "WebClient.Builder must not be null")
                .baseUrl(baseUrl)
                .build();
        this.llmProperties = Objects.requireNonNull(llmProperties, "LlmProperties must not be null");
        this.baseUrl = Objects.requireNonNull(baseUrl, "baseUrl must not be null");
    }

    @Override
    public LLMProvider getProvider() {
        return LLMProvider.GEMINI;
    }

    @Override
    public LLMResponse generate(LLMRequest request) {
        try {
            return generateReactive(request).toFuture().join();
        } catch (RuntimeException ex) {
            throw unwrap(ex);
        }
    }

    @Override
    public CompletableFuture<LLMResponse> generateAsync(LLMRequest request) {
        return generateReactive(request)
                .toFuture()
                .exceptionally(ex -> {
                    throw new CompletionException(unwrap(ex));
                });
    }

    @Override
    public Mono<LLMResponse> generateReactive(LLMRequest request) {
        GeminiGenerateRequest payload = buildPayload(request);
        String apiKey = resolveApiKey();
        String model = resolveModel(request);

        return webClient.post()
                .uri(uriBuilder -> uriBuilder
                        .path("/v1beta/models/{model}:generateContent")
                        .build(model))
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .header("x-goog-api-key", apiKey)
                .bodyValue(payload)
                .retrieve()
                .bodyToMono(GeminiGenerateResponse.class)
                .timeout(Duration.ofMillis(llmProperties.getRequestTimeoutMs()))
                .map(response -> toLlmResponse(response, model))
                .onErrorMap(this::mapError);
    }

    private GeminiGenerateRequest buildPayload(LLMRequest request) {
        GeminiGenerateRequest payload = new GeminiGenerateRequest();
        payload.contents = List.of(content("user", request.getPrompt()));

        if (request.getSystemMessage() != null && !request.getSystemMessage().isBlank()) {
            payload.systemInstruction = content("system", request.getSystemMessage());
        }

        GeminiGenerationConfig generationConfig = new GeminiGenerationConfig();
        generationConfig.maxOutputTokens = request.getMaxTokens() > 0
                ? request.getMaxTokens()
                : llmProperties.getMaxTokens();
        generationConfig.temperature = request.getTemperature() >= 0.0
                ? request.getTemperature()
                : llmProperties.getTemperature();

        Object topP = request.getParameters() != null ? request.getParameters().get("topP") : null;
        if (topP instanceof Number number) {
            generationConfig.topP = number.doubleValue();
        }

        Object topK = request.getParameters() != null ? request.getParameters().get("topK") : null;
        if (topK instanceof Number number) {
            generationConfig.topK = number.intValue();
        }

        Object stop = request.getParameters() != null ? request.getParameters().get("stopSequences") : null;
        if (stop instanceof List<?> stopList) {
            generationConfig.stopSequences = stopList.stream()
                    .filter(String.class::isInstance)
                    .map(String.class::cast)
                    .toList();
        }

        payload.generationConfig = generationConfig;
        return payload;
    }

    private GeminiContent content(String role, String text) {
        GeminiContent content = new GeminiContent();
        content.role = role;
        GeminiPart part = new GeminiPart();
        part.text = text;
        content.parts = List.of(part);
        return content;
    }

    private String resolveApiKey() {
        String geminiApiKey = llmProperties.getGemini() != null ? llmProperties.getGemini().getApiKey() : null;
        if (geminiApiKey != null && !geminiApiKey.isBlank()) {
            return geminiApiKey;
        }
        if (llmProperties.getApiKey() != null && !llmProperties.getApiKey().isBlank()) {
            return llmProperties.getApiKey();
        }
        throw new LLMException(
                LLMException.ErrorCode.LLM_AUTH_ERROR,
                "Gemini API key is missing. Configure vnova.llm.gemini.api-key or vnova.llm.api-key");
    }

    private String resolveModel(LLMRequest request) {
        Object requestedModel = request.getParameters() != null ? request.getParameters().get("model") : null;
        if (requestedModel instanceof String model && !model.isBlank()) {
            return model;
        }
        return llmProperties.getModel();
    }

    private LLMResponse toLlmResponse(GeminiGenerateResponse response, String model) {
        String content = extractText(response);
        LLMResponse llmResponse = new LLMResponse();
        llmResponse.setContent(content);
        llmResponse.setModel(response != null && response.modelVersion != null && !response.modelVersion.isBlank()
                ? response.modelVersion
                : model);
        llmResponse.setProviderName(getProvider().name());
        llmResponse.setTokenUsage(toTokenUsage(response != null ? response.usageMetadata : null));
        llmResponse.setMetadata(metadata(response));
        return llmResponse;
    }

    private String extractText(GeminiGenerateResponse response) {
        if (response == null || response.candidates == null || response.candidates.isEmpty()) {
            throw new LLMException(
                    LLMException.ErrorCode.LLM_MAPPING_ERROR,
                    "Gemini response did not contain any candidates");
        }

        StringBuilder text = new StringBuilder();
        for (GeminiCandidate candidate : response.candidates) {
            if (candidate == null || candidate.content == null || candidate.content.parts == null) {
                continue;
            }
            for (GeminiPart part : candidate.content.parts) {
                if (part != null && part.text != null) {
                    text.append(part.text);
                }
            }
            if (!text.isEmpty()) {
                break;
            }
        }

        if (text.isEmpty()) {
            throw new LLMException(
                    LLMException.ErrorCode.LLM_MAPPING_ERROR,
                    "Gemini response did not contain any text parts");
        }
        return text.toString();
    }

    private LLMResponse.TokenUsage toTokenUsage(GeminiUsageMetadata usageMetadata) {
        if (usageMetadata == null) {
            return LLMResponse.TokenUsage.of(0, 0);
        }

        int promptTokens = defaultInt(usageMetadata.promptTokenCount);
        int completionTokens = defaultInt(usageMetadata.candidatesTokenCount);
        int totalTokens = usageMetadata.totalTokenCount != null
                ? usageMetadata.totalTokenCount
                : promptTokens + completionTokens;

        return new LLMResponse.TokenUsage(promptTokens, completionTokens, totalTokens);
    }

    private Map<String, Object> metadata(GeminiGenerateResponse response) {
        Map<String, Object> metadata = new LinkedHashMap<>();
        metadata.put("adapter", getClass().getSimpleName());
        metadata.put("baseUrl", baseUrl);
        if (response != null) {
            if (response.responseId != null) {
                metadata.put("responseId", response.responseId);
            }
            if (response.promptFeedback != null && response.promptFeedback.blockReason != null) {
                metadata.put("blockReason", response.promptFeedback.blockReason);
            }
            if (response.candidates != null) {
                List<String> finishReasons = new ArrayList<>();
                for (GeminiCandidate candidate : response.candidates) {
                    if (candidate != null && candidate.finishReason != null && !candidate.finishReason.isBlank()) {
                        finishReasons.add(candidate.finishReason);
                    }
                }
                if (!finishReasons.isEmpty()) {
                    metadata.put("finishReasons", finishReasons);
                }
            }
        }
        return metadata;
    }

    private RuntimeException mapError(Throwable throwable) {
        Throwable unwrapped = Exceptions.unwrap(throwable);
        if (unwrapped instanceof LLMException llmException) {
            return llmException;
        }
        if (unwrapped instanceof WebClientResponseException responseException) {
            int status = responseException.getStatusCode().value();
            String responseBody = responseException.getResponseBodyAsString();
            log.error("Gemini provider error. status={} body={}", status, truncate(responseBody), responseException);
            if (status == 401 || status == 403) {
                return new LLMException(
                        LLMException.ErrorCode.LLM_AUTH_ERROR,
                        "Gemini authentication failed. Response: " + truncate(responseBody),
                        responseException);
            }
            if (status == 429) {
                return new LLMException(
                        LLMException.ErrorCode.LLM_RATE_LIMIT,
                        "Gemini rate limit exceeded. Response: " + truncate(responseBody),
                        responseException);
            }
            return new LLMException(
                    LLMException.ErrorCode.LLM_PROVIDER_ERROR,
                    "Gemini provider returned HTTP " + status + ". Response: " + truncate(responseBody),
                    responseException);
        }
        if (unwrapped instanceof java.util.concurrent.TimeoutException) {
            return new LLMException(
                    LLMException.ErrorCode.LLM_TIMEOUT,
                    "Gemini request timed out",
                    unwrapped);
        }
        return new LLMException(
                LLMException.ErrorCode.LLM_UNKNOWN_ERROR,
                "Gemini provider call failed",
                unwrapped);
    }

    private RuntimeException unwrap(Throwable throwable) {
        Throwable current = throwable;
        while (current instanceof CompletionException && current.getCause() != null) {
            current = current.getCause();
        }
        if (current instanceof RuntimeException runtimeException) {
            return runtimeException;
        }
        return new RuntimeException(current);
    }

    private int defaultInt(Integer value) {
        return value != null ? value : 0;
    }

    private String truncate(String value) {
        if (value == null || value.isBlank()) {
            return "<empty>";
        }
        String normalized = value.replaceAll("\\s+", " ").trim();
        return normalized.length() > 500 ? normalized.substring(0, 500) + "..." : normalized;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    static class GeminiGenerateRequest {
        public List<GeminiContent> contents;

        @JsonProperty("system_instruction")
        public GeminiContent systemInstruction;

        @JsonProperty("generationConfig")
        public GeminiGenerationConfig generationConfig;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    static class GeminiContent {
        public String role;
        public List<GeminiPart> parts;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    static class GeminiPart {
        public String text;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    static class GeminiGenerationConfig {
        @JsonProperty("maxOutputTokens")
        public Integer maxOutputTokens;

        public Double temperature;

        @JsonProperty("topP")
        public Double topP;

        @JsonProperty("topK")
        public Integer topK;

        @JsonProperty("stopSequences")
        public List<String> stopSequences;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    static class GeminiGenerateResponse {
        public List<GeminiCandidate> candidates;
        public GeminiUsageMetadata usageMetadata;
        public String modelVersion;
        public String responseId;
        public GeminiPromptFeedback promptFeedback;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    static class GeminiCandidate {
        public GeminiContent content;
        public String finishReason;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    static class GeminiUsageMetadata {
        public Integer promptTokenCount;
        public Integer candidatesTokenCount;
        public Integer totalTokenCount;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    static class GeminiPromptFeedback {
        public String blockReason;
    }
}
