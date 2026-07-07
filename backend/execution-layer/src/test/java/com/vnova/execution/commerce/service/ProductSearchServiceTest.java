package com.vnova.execution.commerce.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.vnova.execution.commerce.dto.ProductSearchRequest;
import com.vnova.execution.commerce.dto.ProductSearchResponse;
import com.vnova.execution.plugin.ProductExecutionGateway;
import com.vnova.execution.plugin.model.Product;
import com.vnova.execution.plugin.model.StockState;

import reactor.core.publisher.Flux;

class ProductSearchServiceTest {

    private ProductExecutionGateway productExecutionGateway;
    private ProductSearchService productSearchService;

    @BeforeEach
    void setUp() {
        productExecutionGateway = mock(ProductExecutionGateway.class);
        productSearchService = new ProductSearchService(productExecutionGateway);
    }

    @Test
    void search_usesTranscriptWhenQueryIsMissing() {
        Product product = product("p-1", "Running Shoes", "Footwear", StockState.IN_STOCK);
        when(productExecutionGateway.searchProducts("running shoes")).thenReturn(Flux.just(product));

        ProductSearchRequest request = new ProductSearchRequest();
        request.setTranscript("running shoes");

        ProductSearchResponse response = productSearchService.search(request).block();

        assertNotNull(response);
        assertEquals("running shoes", response.getQuery());
        assertEquals(1, response.getTotalMatches());
        assertEquals("Running Shoes", response.getProducts().get(0).getName());
    }

    @Test
    void search_filtersByCategoryAndLimitsToFiveResults() {
        when(productExecutionGateway.searchProducts("shoe")).thenReturn(Flux.just(
                product("1", "Trail Shoe", "Footwear", StockState.IN_STOCK),
                product("2", "Road Shoe", "Footwear", StockState.LOW_STOCK),
                product("3", "Backpack", "Accessories", StockState.IN_STOCK),
                product("4", "Court Shoe", "Footwear", StockState.IN_STOCK),
                product("5", "Trainer", "Footwear", StockState.IN_STOCK),
                product("6", "Sprint Shoe", "Footwear", StockState.IN_STOCK)));

        ProductSearchRequest request = new ProductSearchRequest();
        request.setQuery("shoe");
        request.setCategory("Footwear");
        request.setLimit(5);

        ProductSearchResponse response = productSearchService.search(request).block();

        assertNotNull(response);
        assertEquals(5, response.getLimit());
        assertEquals(5, response.getTotalMatches());
        assertEquals(5, response.getProducts().size());
        assertEquals("Footwear", response.getProducts().get(0).getCategory());
    }

    @Test
    void search_filtersByCategoryAndPriceRange() {
        when(productExecutionGateway.searchProducts("electronics")).thenReturn(Flux.just(
                productWithPrice("1", "Budget Earbuds", "Electronics", BigDecimal.valueOf(999), StockState.IN_STOCK),
                productWithPrice("2", "Premium Headphones", "Electronics", BigDecimal.valueOf(24999), StockState.IN_STOCK),
                productWithPrice("3", "Smart Speaker", "Electronics", BigDecimal.valueOf(4999), StockState.IN_STOCK)));

        ProductSearchRequest request = new ProductSearchRequest();
        request.setQuery("electronics");
        request.setCategory("Electronics");
        request.setMinPrice(BigDecimal.valueOf(1000));
        request.setMaxPrice(BigDecimal.valueOf(25000));
        request.setLimit(5);

        ProductSearchResponse response = productSearchService.search(request).block();

        assertNotNull(response);
        assertEquals(2, response.getProducts().size());
        assertEquals("Premium Headphones", response.getProducts().get(0).getName());
        assertEquals("Smart Speaker", response.getProducts().get(1).getName());
    }

    @Test
    void search_withoutQueryFallsBackToAllProducts() {
        when(productExecutionGateway.getAllProducts()).thenReturn(Flux.just(
                product("1", "Coffee Mug", "Home", StockState.IN_STOCK),
                product("2", "Desk Lamp", "Home", StockState.LOW_STOCK)));

        ProductSearchRequest request = new ProductSearchRequest();
        request.setLimit(2);

        ProductSearchResponse response = productSearchService.search(request).block();

        assertNotNull(response);
        assertEquals(2, response.getProducts().size());
        assertEquals("IN_STOCK", response.getProducts().get(0).getAvailability());
    }

    private Product product(String id, String name, String category, StockState stockState) {
        Product product = new Product();
        product.setId(id);
        product.setName(name);
        product.setCategory(category);
        product.setPrice(BigDecimal.valueOf(999));
        product.setCurrency("INR");
        product.setDescription(name + " description");
        product.setStockQuantity(stockState == StockState.OUT_OF_STOCK ? 0 : 10);
        product.setStockState(stockState);
        return product;
    }

    private Product productWithPrice(String id, String name, String category, BigDecimal price, StockState stockState) {
        Product product = product(id, name, category, stockState);
        product.setPrice(price);
        return product;
    }
}
