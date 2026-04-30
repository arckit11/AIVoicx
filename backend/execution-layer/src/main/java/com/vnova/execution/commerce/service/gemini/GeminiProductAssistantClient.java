package com.vnova.execution.commerce.service.gemini;

import com.vnova.execution.commerce.dto.ProductSearchResponse;

import reactor.core.publisher.Mono;

public interface GeminiProductAssistantClient {

    Mono<GeminiFunctionCallResult> requestProductSearchTool(String transcript, Integer limit, String category);

    Mono<GeminiAssistantReply> requestFinalAnswer(
            String transcript,
            GeminiFunctionCall functionCall,
            ProductSearchResponse searchResponse);
}
