package com.vnova.execution.commerce.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vnova.execution.commerce.dto.ProductAssistantRequest;
import com.vnova.execution.commerce.dto.ProductAssistantResponse;
import com.vnova.execution.commerce.dto.ProductSearchResponse;
import com.vnova.execution.commerce.dto.ProductSearchResultItem;
import com.vnova.execution.commerce.service.gemini.GeminiAssistantReply;
import com.vnova.execution.commerce.service.gemini.GeminiFunctionCall;
import com.vnova.execution.commerce.service.gemini.GeminiFunctionCallResult;
import com.vnova.execution.commerce.service.gemini.GeminiProductAssistantClient;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import reactor.core.publisher.Mono;

class GeminiProductAssistantServiceTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    private GeminiProductAssistantClient geminiClient;
    private ProductSearchService productSearchService;
    private GeminiProductAssistantService geminiProductAssistantService;

    @BeforeEach
    void setUp() {
        geminiClient = mock(GeminiProductAssistantClient.class);
        productSearchService = mock(ProductSearchService.class);
        geminiProductAssistantService = new GeminiProductAssistantService(geminiClient, productSearchService);
    }

    @Test
    void handle_runsGeminiToolCallThenFormatsFinalAnswer() {
        ProductAssistantRequest request = new ProductAssistantRequest();
        request.setTranscript("Show me red shoes under 2000");
        request.setLimit(3);

        GeminiFunctionCall functionCall = new GeminiFunctionCall(
                "call-1",
                "search_products",
                objectMapper.valueToTree(java.util.Map.of(
                        "query", "red shoes",
                        "category", "Footwear",
                        "limit", 3)),
                "thought-1");

        ProductSearchResponse searchResponse = new ProductSearchResponse();
        searchResponse.setQuery("red shoes");
        searchResponse.setCategory("Footwear");
        searchResponse.setLimit(3);
        searchResponse.setTotalMatches(1);
        ProductSearchResultItem item = new ProductSearchResultItem();
        item.setId("p-1");
        item.setName("Red Running Shoe");
        item.setAvailability("IN_STOCK");
        item.setCurrency("INR");
        item.setStockQuantity(8);
        item.setDescription("Lightweight running shoe");
        item.setPrice(java.math.BigDecimal.valueOf(1999));
        searchResponse.setProducts(java.util.List.of(item));

        when(geminiClient.requestProductSearchTool(eq(request.getTranscript()), eq(3), eq(null)))
                .thenReturn(Mono.just(new GeminiFunctionCallResult(functionCall, "gemini-2.5-flash", "resp-tool")));
        when(productSearchService.search(any())).thenReturn(Mono.just(searchResponse));
        when(geminiClient.requestFinalAnswer(eq(request.getTranscript()), eq(functionCall), eq(searchResponse)))
                .thenReturn(Mono.just(new GeminiAssistantReply(
                        "I found one good option: Red Running Shoe for INR 1999, and it is in stock.",
                        "gemini-2.5-flash",
                        "resp-final")));

        ProductAssistantResponse response = geminiProductAssistantService.handle(request).block();

        assertNotNull(response);
        assertEquals(request.getTranscript(), response.getTranscript());
        assertEquals(true, response.isToolInvoked());
        assertEquals("search_products", response.getToolName());
        assertEquals("gemini-2.5-flash", response.getModel());
        assertEquals("resp-final", response.getResponseId());
        assertEquals("red shoes", response.getSearchResult().getQuery());
        assertEquals("I found one good option: Red Running Shoe for INR 1999, and it is in stock.",
                response.getAssistantResponse());
    }

    @Test
    void handle_fallsBackToTranscriptSearchWhenGeminiSkipsToolCall() {
        ProductAssistantRequest request = new ProductAssistantRequest();
        request.setTranscript("show me headphones");
        request.setLimit(2);

        ProductSearchResponse searchResponse = new ProductSearchResponse();
        searchResponse.setQuery("show me headphones");
        searchResponse.setLimit(2);
        searchResponse.setTotalMatches(1);
        ProductSearchResultItem item = new ProductSearchResultItem();
        item.setId("p-2");
        item.setName("Noise Cancelling Headphones");
        item.setAvailability("IN_STOCK");
        item.setCurrency("INR");
        item.setStockQuantity(5);
        item.setPrice(java.math.BigDecimal.valueOf(4999));
        searchResponse.setProducts(java.util.List.of(item));

        when(geminiClient.requestProductSearchTool(eq(request.getTranscript()), eq(2), eq(null)))
                .thenReturn(Mono.error(new IllegalStateException("Gemini did not return a function call for product search")));
        when(productSearchService.search(any())).thenReturn(Mono.just(searchResponse));
        when(geminiClient.requestFinalAnswer(eq(request.getTranscript()), any(), eq(searchResponse)))
                .thenReturn(Mono.just(new GeminiAssistantReply(
                        "I found Noise Cancelling Headphones for INR 4999.",
                        "gemini-2.5-flash",
                        "resp-final")));

        ProductAssistantResponse response = geminiProductAssistantService.handle(request).block();

        assertNotNull(response);
        assertEquals("search_products", response.getToolName());
        assertEquals("show me headphones", response.getSearchResult().getQuery());
        assertEquals("I found Noise Cancelling Headphones for INR 4999.", response.getAssistantResponse());
    }

    @Test
    void handle_fallsBackToLocalSummaryWhenGeminiSkipsFinalText() {
        ProductAssistantRequest request = new ProductAssistantRequest();
        request.setTranscript("show me headphones");
        request.setLimit(1);

        GeminiFunctionCall functionCall = new GeminiFunctionCall(
                "call-2",
                "search_products",
                objectMapper.valueToTree(java.util.Map.of(
                        "query", "headphones",
                        "limit", 1)),
                null);

        ProductSearchResponse searchResponse = new ProductSearchResponse();
        searchResponse.setQuery("headphones");
        searchResponse.setLimit(1);
        searchResponse.setTotalMatches(1);
        ProductSearchResultItem item = new ProductSearchResultItem();
        item.setId("p-3");
        item.setName("Studio Headphones");
        item.setAvailability("LOW_STOCK");
        item.setCurrency("INR");
        item.setStockQuantity(2);
        item.setPrice(java.math.BigDecimal.valueOf(6999));
        searchResponse.setProducts(java.util.List.of(item));

        when(geminiClient.requestProductSearchTool(eq(request.getTranscript()), eq(1), eq(null)))
                .thenReturn(Mono.just(new GeminiFunctionCallResult(functionCall, "gemini-2.5-flash", "resp-tool")));
        when(productSearchService.search(any())).thenReturn(Mono.just(searchResponse));
        when(geminiClient.requestFinalAnswer(eq(request.getTranscript()), eq(functionCall), eq(searchResponse)))
                .thenReturn(Mono.error(new IllegalStateException("Gemini did not return assistant text")));

        ProductAssistantResponse response = geminiProductAssistantService.handle(request).block();

        assertNotNull(response);
        assertEquals("fallback-local-search", response.getModel());
        assertEquals("I found 1 matching product: Studio Headphones for INR 6999 (low stock)",
                response.getAssistantResponse());
    }
}
