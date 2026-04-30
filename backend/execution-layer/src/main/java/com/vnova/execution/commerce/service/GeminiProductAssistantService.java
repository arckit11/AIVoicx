package com.vnova.execution.commerce.service;

import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;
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

    public GeminiProductAssistantService(
            GeminiProductAssistantClient geminiProductAssistantClient,
            ProductSearchService productSearchService) {
        this.geminiProductAssistantClient = geminiProductAssistantClient;
        this.productSearchService = productSearchService;
    }

    public Mono<ProductAssistantResponse> handle(ProductAssistantRequest request) {
        return geminiProductAssistantClient
                .requestProductSearchTool(request.getTranscript(), request.getLimit(), request.getCategory())
                .flatMap(toolCall -> executeToolCall(request, toolCall)
                        .flatMap(searchResponse -> geminiProductAssistantClient
                                .requestFinalAnswer(request.getTranscript(), toolCall.functionCall(), searchResponse)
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
