package com.vnova.execution.commerce.service;

import java.math.BigDecimal;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vnova.execution.commerce.dto.ProductAssistantRequest;
import com.vnova.execution.commerce.dto.ProductAssistantResponse;
import com.vnova.execution.commerce.dto.ProductSearchRequest;
import com.vnova.execution.commerce.dto.ProductSearchResponse;
import com.vnova.execution.commerce.service.gemini.GeminiAssistantReply;
import com.vnova.execution.commerce.service.gemini.GeminiFunctionCall;
import com.vnova.execution.commerce.service.gemini.GeminiFunctionCallResult;
import com.vnova.execution.commerce.service.gemini.GeminiProductAssistantClient;

import reactor.core.publisher.Mono;

@Service
public class GeminiProductAssistantService {

    private static final String TOOL_NAME = "search_products";

    private final GeminiProductAssistantClient geminiProductAssistantClient;
    private final ProductSearchService productSearchService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public GeminiProductAssistantService(
            GeminiProductAssistantClient geminiProductAssistantClient,
            ProductSearchService productSearchService) {
        this.geminiProductAssistantClient = geminiProductAssistantClient;
        this.productSearchService = productSearchService;
    }

    public Mono<ProductAssistantResponse> handle(ProductAssistantRequest request) {
        return geminiProductAssistantClient
                .requestProductSearchTool(request.getTranscript(), request.getLimit(), request.getCategory())
                .onErrorResume(IllegalStateException.class, error ->
                        Mono.just(fallbackToolCall(request)))
                .flatMap(toolCall -> executeToolCall(request, toolCall)
                        .flatMap(searchResponse -> geminiProductAssistantClient
                                .requestFinalAnswer(request.getTranscript(), toolCall.functionCall(), searchResponse)
                                .onErrorResume(IllegalStateException.class,
                                        error -> Mono.just(fallbackAssistantReply(searchResponse)))
                                .map(reply -> buildAssistantResponse(request, toolCall, searchResponse, reply))));
    }

    private Mono<ProductSearchResponse> executeToolCall(
            ProductAssistantRequest request,
            GeminiFunctionCallResult toolCall) {
        GeminiFunctionCall functionCall = toolCall.functionCall();
        if (!TOOL_NAME.equals(functionCall.name())) {
            return Mono.error(new IllegalStateException("Unexpected Gemini tool call: " + functionCall.name()));
        }

        ProductSearchRequest searchRequest = new ProductSearchRequest();
        searchRequest.setTranscript(request.getTranscript());
        searchRequest.setQuery(readString(functionCall.arguments(), "query"));
        searchRequest.setCategory(firstNonBlank(
                readString(functionCall.arguments(), "category"),
                request.getCategory()));
        searchRequest.setMinPrice(firstNonNullBigDecimal(
                readBigDecimal(functionCall.arguments(), "minPrice"),
                request.getMinPrice()));
        searchRequest.setMaxPrice(firstNonNullBigDecimal(
                readBigDecimal(functionCall.arguments(), "maxPrice"),
                request.getMaxPrice()));
        searchRequest.setLimit(clampLimit(readInteger(functionCall.arguments(), "limit"), request.getLimit()));
        return productSearchService.search(searchRequest);
    }

    private ProductAssistantResponse buildAssistantResponse(
            ProductAssistantRequest request,
            GeminiFunctionCallResult toolCall,
            ProductSearchResponse searchResponse,
            GeminiAssistantReply reply) {
        ProductAssistantResponse response = new ProductAssistantResponse();
        response.setTranscript(request.getTranscript());
        response.setToolInvoked(true);
        response.setToolName(toolCall.functionCall().name());
        response.setSearchResult(searchResponse);
        response.setAssistantResponse(reply.text());
        response.setModel(reply.model());
        response.setResponseId(reply.responseId());
        return response;
    }

    private GeminiFunctionCallResult fallbackToolCall(ProductAssistantRequest request) {
        Map<String, Object> argumentsPayload = new java.util.LinkedHashMap<>();
        argumentsPayload.put("query", request.getTranscript().trim());
        argumentsPayload.put("limit", clampLimit(null, request.getLimit()));
        if (request.getCategory() != null && !request.getCategory().isBlank()) {
            argumentsPayload.put("category", request.getCategory().trim());
        }
        if (request.getMinPrice() != null) {
            argumentsPayload.put("minPrice", request.getMinPrice());
        }
        if (request.getMaxPrice() != null) {
            argumentsPayload.put("maxPrice", request.getMaxPrice());
        }
        JsonNode arguments = objectMapper.valueToTree(argumentsPayload);
        return new GeminiFunctionCallResult(
                new GeminiFunctionCall(null, TOOL_NAME, arguments, null),
                "fallback-local-search",
                null);
    }

    private GeminiAssistantReply fallbackAssistantReply(ProductSearchResponse searchResponse) {
        return new GeminiAssistantReply(
                summarizeSearchResponse(searchResponse),
                "fallback-local-search",
                null);
    }

    private String summarizeSearchResponse(ProductSearchResponse searchResponse) {
        if (searchResponse.getProducts() == null || searchResponse.getProducts().isEmpty()) {
            return "I couldn't find any matching products right now.";
        }

        StringBuilder summary = new StringBuilder("I found ");
        int count = searchResponse.getProducts().size();
        summary.append(count).append(count == 1 ? " matching product: " : " matching products: ");

        for (int i = 0; i < count; i++) {
            com.vnova.execution.commerce.dto.ProductSearchResultItem product = searchResponse.getProducts().get(i);
            if (i > 0) {
                summary.append(i == count - 1 ? ", and " : ", ");
            }
            summary.append(product.getName());
            if (product.getPrice() != null) {
                summary.append(" for ");
                if (product.getCurrency() != null && !product.getCurrency().isBlank()) {
                    summary.append(product.getCurrency()).append(' ');
                }
                summary.append(product.getPrice());
            }
            if (product.getAvailability() != null && !product.getAvailability().isBlank()) {
                summary.append(" (").append(product.getAvailability().replace('_', ' ').toLowerCase()).append(')');
            }
        }

        return summary.toString();
    }

    private String readString(JsonNode node, String fieldName) {
        if (node == null) {
            return null;
        }
        JsonNode value = node.path(fieldName);
        if (value.isMissingNode() || value.isNull()) {
            return null;
        }
        String text = value.asText().trim();
        return text.isEmpty() ? null : text;
    }

    private Integer readInteger(JsonNode node, String fieldName) {
        if (node == null) {
            return null;
        }
        JsonNode value = node.path(fieldName);
        if (value.isMissingNode() || value.isNull()) {
            return null;
        }
        return value.isInt() ? value.intValue() : value.asInt();
    }

    private BigDecimal readBigDecimal(JsonNode node, String fieldName) {
        if (node == null) {
            return null;
        }
        JsonNode value = node.path(fieldName);
        if (value.isMissingNode() || value.isNull()) {
            return null;
        }
        if (value.isNumber()) {
            return value.decimalValue();
        }
        String text = value.asText().trim();
        return text.isEmpty() ? null : new BigDecimal(text);
    }

    private BigDecimal firstNonNullBigDecimal(BigDecimal first, BigDecimal second) {
        return first != null ? first : second;
    }

    private Integer clampLimit(Integer toolLimit, Integer requestLimit) {
        Integer selected = toolLimit != null ? toolLimit : requestLimit;
        if (selected == null) {
            return 5;
        }
        return Math.max(1, Math.min(selected, 5));
    }

    private String firstNonBlank(String first, String second) {
        if (first != null && !first.isBlank()) {
            return first;
        }
        if (second != null && !second.isBlank()) {
            return second;
        }
        return null;
    }
}
