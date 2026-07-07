package com.vnova.execution.commerce.service.gemini;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vnova.execution.commerce.dto.ProductSearchResponse;

import reactor.core.publisher.Mono;

@Component
public class GeminiProductAssistantClientImpl implements GeminiProductAssistantClient {

    private static final String TOOL_NAME = "search_products";

    private final WebClient webClient;
    private final ObjectMapper objectMapper;
    private final String apiKey;
    private final String model;
    private final int maxTokens;
    private final double temperature;
    private final long timeoutMs;

    public GeminiProductAssistantClientImpl(
            WebClient.Builder webClientBuilder,
            ObjectMapper objectMapper,
            @Value("${vnova.llm.base-url:https://generativelanguage.googleapis.com}") String baseUrl,
            @Value("${vnova.llm.gemini.api-key:${vnova.llm.api-key:}}") String apiKey,
            @Value("${vnova.llm.model:gemini-2.5-flash}") String model,
            @Value("${vnova.llm.max-tokens:1024}") int maxTokens,
            @Value("${vnova.llm.temperature:0.1}") double temperature,
            @Value("${vnova.llm.request-timeout-ms:30000}") long timeoutMs) {
        this.webClient = webClientBuilder.baseUrl(baseUrl).build();
        this.objectMapper = objectMapper;
        this.apiKey = apiKey;
        this.model = model;
        this.maxTokens = maxTokens;
        this.temperature = temperature;
        this.timeoutMs = timeoutMs;
    }

    @Override
    public Mono<GeminiFunctionCallResult> requestProductSearchTool(String transcript, Integer limit, String category) {
        return generateContent(toolSelectionPayload(transcript, limit, category))
                .map(this::extractFunctionCallResult);
    }

    @Override
    public Mono<GeminiAssistantReply> requestFinalAnswer(
            String transcript,
            GeminiFunctionCall functionCall,
            ProductSearchResponse searchResponse) {
        return generateContent(finalAnswerPayload(transcript, functionCall, searchResponse))
                .map(this::extractAssistantReply);
    }

    private Mono<JsonNode> generateContent(Map<String, Object> payload) {
        if (apiKey == null || apiKey.isBlank()) {
            return Mono.error(new IllegalStateException(
                    "Gemini API key is missing. Configure vnova.llm.gemini.api-key or vnova.llm.api-key"));
        }

        return webClient.post()
                .uri(uriBuilder -> uriBuilder.path("/v1beta/models/{model}:generateContent").build(model))
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .header("x-goog-api-key", apiKey)
                .bodyValue(payload)
                .retrieve()
                .onStatus(HttpStatusCode::isError, response -> response.bodyToMono(String.class)
                        .defaultIfEmpty("")
                        .flatMap(body -> Mono.error(new IllegalStateException(
                                "Gemini API request failed with status "
                                        + response.statusCode().value()
                                        + " and body: "
                                        + body))))
                .bodyToMono(JsonNode.class)
                .timeout(Duration.ofMillis(timeoutMs));
    }

    private Map<String, Object> toolSelectionPayload(String transcript, Integer limit, String category) {
        StringBuilder userPrompt = new StringBuilder(transcript);
        if (category != null && !category.isBlank()) {
            userPrompt.append("\nPreferred category: ").append(category);
        }
        if (limit != null) {
            userPrompt.append("\nPreferred limit: ").append(Math.max(1, Math.min(limit, 5)));
        }

        Map<String, Object> functionParameters = Map.of(
                "type", "object",
                "properties", Map.of(
                        "query", Map.of(
                                "type", "string",
                                "description", "Concise product search phrase derived from the user request"),
                        "category", Map.of(
                                "type", "string",
                                "description", "Optional product category filter"),
                        "minPrice", Map.of(
                                "type", "number",
                                "description", "Optional minimum price to filter product results"),
                        "maxPrice", Map.of(
                                "type", "number",
                                "description", "Optional maximum price to filter product results"),
                        "limit", Map.of(
                                "type", "integer",
                                "description", "Number of products to return, from 1 to 5")),
                "required", List.of("query"));

        Map<String, Object> functionDeclaration = Map.of(
                "name", TOOL_NAME,
                "description", "Search the live product catalog in Postgres and return matching products.",
                "parameters", functionParameters);

        return Map.of(
                "system_instruction", content(List.of(textPart(
                        "You are a shopping assistant. Always use the search_products tool before answering product "
                                + "discovery requests. Extract a concise search query from the user's transcript. "
                                + "If the user mentions a category, pass it. Keep limit between 1 and 5."))),
                "contents", List.of(content("user", List.of(textPart(userPrompt.toString())))),
                "tools", List.of(Map.of(
                        "functionDeclarations", List.of(functionDeclaration))),
                "toolConfig", Map.of(
                        "functionCallingConfig", Map.of(
                                "mode", "ANY",
                                "allowedFunctionNames", List.of(TOOL_NAME))),
                "generationConfig", Map.of(
                        "temperature", 0.0,
                        "maxOutputTokens", Math.min(maxTokens, 512)));
    }

    private Map<String, Object> finalAnswerPayload(
            String transcript,
            GeminiFunctionCall functionCall,
            ProductSearchResponse searchResponse) {
        Map<String, Object> functionCallPayload = new LinkedHashMap<>();
        if (functionCall.id() != null && !functionCall.id().isBlank()) {
            functionCallPayload.put("id", functionCall.id());
        }
        functionCallPayload.put("name", functionCall.name());
        functionCallPayload.put("args", objectMapper.convertValue(functionCall.arguments(), Map.class));

        Map<String, Object> functionResponsePayload = new LinkedHashMap<>();
        if (functionCall.id() != null && !functionCall.id().isBlank()) {
            functionResponsePayload.put("id", functionCall.id());
        }
        functionResponsePayload.put("name", functionCall.name());
        functionResponsePayload.put("response", objectMapper.convertValue(searchResponse, Map.class));

        return Map.of(
                "system_instruction", content(List.of(textPart(
                        "You are a shopping assistant. Answer naturally using only the tool result. "
                                + "Mention up to the returned products, highlight price and availability, "
                                + "and say clearly if no matching products were found."))),
                "contents", List.of(
                        content("user", List.of(textPart(transcript))),
                        content("model", List.of(Map.of(
                                "functionCall", functionCallPayload))),
                        content("user", List.of(Map.of(
                                "functionResponse", functionResponsePayload)))),
                "tools", List.of(Map.of(
                        "functionDeclarations", List.of(functionDeclaration()))),
                "generationConfig", Map.of(
                        "temperature", temperature,
                        "maxOutputTokens", maxTokens));
    }

    GeminiFunctionCallResult extractFunctionCallResult(JsonNode response) {
        JsonNode functionCallNode = null;
        JsonNode thoughtSignatureNode = null;
        for (JsonNode part : parts(response)) {
            JsonNode candidateFunctionCall = part.path("functionCall");
            if (!candidateFunctionCall.isMissingNode() && !candidateFunctionCall.isNull()) {
                functionCallNode = candidateFunctionCall;
                thoughtSignatureNode = part.path("thoughtSignature");
                break;
            }
        }

        if (functionCallNode == null) {
            throw new IllegalStateException("Gemini did not return a function call for product search");
        }
        GeminiFunctionCall functionCall = new GeminiFunctionCall(
                functionCallNode.path("id").asText(null),
                functionCallNode.path("name").asText(),
                functionCallNode.path("args"),
                thoughtSignatureNode == null ? null : thoughtSignatureNode.asText(null));
        return new GeminiFunctionCallResult(
                functionCall,
                response.path("modelVersion").asText(model),
                response.path("responseId").asText(null));
    }

    GeminiAssistantReply extractAssistantReply(JsonNode response) {
        StringBuilder text = new StringBuilder();
        boolean sawFunctionCall = false;
        for (JsonNode part : parts(response)) {
            JsonNode textNode = part.path("text");
            if (!textNode.isMissingNode() && !textNode.asText().isBlank()) {
                if (text.length() > 0) {
                    text.append(' ');
                }
                text.append(textNode.asText().trim());
            }
            JsonNode functionCallNode = part.path("functionCall");
            if (!functionCallNode.isMissingNode() && !functionCallNode.isNull()) {
                sawFunctionCall = true;
            }
        }
        if (text.length() == 0) {
            throw new IllegalStateException(
                    "Gemini did not return assistant text. "
                            + "sawFunctionCall=" + sawFunctionCall
                            + ", rawResponse=" + response.toPrettyString());
        }
        return new GeminiAssistantReply(
                text.toString().trim(),
                response.path("modelVersion").asText(model),
                response.path("responseId").asText(null));
    }

    private List<JsonNode> parts(JsonNode response) {
        List<JsonNode> collectedParts = new ArrayList<>();
        JsonNode candidates = response.path("candidates");
        if (candidates.isArray()) {
            Iterator<JsonNode> iterator = candidates.elements();
            while (iterator.hasNext()) {
                JsonNode parts = iterator.next().path("content").path("parts");
                if (parts.isArray()) {
                    parts.forEach(collectedParts::add);
                }
            }
        }
        if (collectedParts.isEmpty()) {
            throw new IllegalStateException("Gemini response did not include any content parts");
        }
        return collectedParts;
    }

    private Map<String, Object> content(List<Map<String, Object>> parts) {
        return Map.of("parts", parts);
    }

    private Map<String, Object> content(String role, List<Map<String, Object>> parts) {
        return Map.of("role", role, "parts", parts);
    }

    private Map<String, Object> textPart(String text) {
        return Map.of("text", text);
    }

    private Map<String, Object> functionDeclaration() {
        return Map.of(
                "name", TOOL_NAME,
                "description", "Search the live product catalog in Postgres and return matching products.",
                "parameters", Map.of(
                        "type", "object",
                        "properties", Map.of(
                                "query", Map.of(
                                        "type", "string",
                                        "description", "Concise product search phrase derived from the user request"),
                                "category", Map.of(
                                        "type", "string",
                                        "description", "Optional product category filter"),
                                "minPrice", Map.of(
                                        "type", "number",
                                        "description", "Optional minimum price to filter product results"),
                                "maxPrice", Map.of(
                                        "type", "number",
                                        "description", "Optional maximum price to filter product results"),
                                "limit", Map.of(
                                        "type", "integer",
                                        "description", "Number of products to return, from 1 to 5")),
                        "required", List.of("query")));
    }

}
