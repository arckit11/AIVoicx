package com.vnova.execution.commerce.controller;

import java.math.BigDecimal;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.vnova.execution.commerce.dto.ProductSearchRequest;
import com.vnova.execution.commerce.dto.ProductSearchResponse;
import com.vnova.execution.commerce.dto.ProductAssistantRequest;
import com.vnova.execution.commerce.dto.ProductAssistantResponse;
import com.vnova.execution.commerce.service.GeminiProductAssistantService;
import com.vnova.execution.commerce.service.ProductSearchService;
import com.vnova.execution.plugin.PluginManager;
import com.vnova.execution.plugin.ProductCatalogPlugin;
import com.vnova.execution.plugin.model.Product;

import jakarta.validation.Valid;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RestController
@Validated
@RequestMapping("/api/execution/products")
public class ExecutionProductController {

    private static final Logger log = LoggerFactory.getLogger(ExecutionProductController.class);

    private final PluginManager pluginManager;
    private final ProductSearchService productSearchService;
    private final GeminiProductAssistantService geminiProductAssistantService;

    @Autowired
    public ExecutionProductController(
            PluginManager pluginManager,
            ProductSearchService productSearchService,
            GeminiProductAssistantService geminiProductAssistantService) {
        this.pluginManager = pluginManager;
        this.productSearchService = productSearchService;
        this.geminiProductAssistantService = geminiProductAssistantService;
    }

    @GetMapping
    public Flux<Product> getAllProducts() {
        ProductCatalogPlugin plugin = pluginManager.getDefaultPlugin();
        log.debug("Fetching all products via {}", plugin.getClass().getSimpleName());
        return plugin.getAllProducts();
    }

    @GetMapping("/{id}")
    public Mono<ResponseEntity<Product>> getProductById(@PathVariable String id) {
        return pluginManager.getDefaultPlugin().getProductById(id)
                .map(ResponseEntity::ok)
                .defaultIfEmpty(ResponseEntity.notFound().build());
    }

    @GetMapping("/category/{category}")
    public Flux<Product> getProductsByCategory(
            @PathVariable String category,
            @RequestParam(value = "minPrice", required = false) BigDecimal minPrice,
            @RequestParam(value = "maxPrice", required = false) BigDecimal maxPrice) {
        Flux<Product> products = pluginManager.getDefaultPlugin().getProductsByCategory(category);

        if (minPrice != null) {
            products = products.filter(product -> product.getPrice() != null && product.getPrice().compareTo(minPrice) >= 0);
        }
        if (maxPrice != null) {
            products = products.filter(product -> product.getPrice() != null && product.getPrice().compareTo(maxPrice) <= 0);
        }

        return products;
    }

    @GetMapping("/search")
    public Mono<ResponseEntity<ProductSearchResponse>> searchProducts(
            @RequestParam(value = "q", required = false, defaultValue = "") String keyword,
            @RequestParam(value = "category", required = false) String category,
            @RequestParam(value = "minPrice", required = false) BigDecimal minPrice,
            @RequestParam(value = "maxPrice", required = false) BigDecimal maxPrice,
            @RequestParam(value = "limit", required = false, defaultValue = "5") int limit) {
        ProductSearchRequest request = new ProductSearchRequest();
        request.setQuery(keyword);
        request.setCategory(category);
        request.setMinPrice(minPrice);
        request.setMaxPrice(maxPrice);
        request.setLimit(Math.max(1, Math.min(limit, 5)));
        return productSearchService.search(request).map(ResponseEntity::ok);
    }

    @PostMapping("/tool-search")
    public Mono<ResponseEntity<ProductSearchResponse>> toolSearchProducts(
            @Valid @RequestBody ProductSearchRequest request) {
        log.debug("Running tool-search for transcript/query input");
        return productSearchService.search(request).map(ResponseEntity::ok);
    }

    @PostMapping("/assistant-search")
    public Mono<ResponseEntity<ProductAssistantResponse>> assistantSearchProducts(
            @Valid @RequestBody ProductAssistantRequest request) {
        log.debug("Running Gemini assistant-search for transcript input");
        return geminiProductAssistantService.handle(request).map(ResponseEntity::ok);
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        ProductCatalogPlugin plugin = pluginManager.getDefaultPlugin();
        return ResponseEntity.ok(Map.of(
                "status", "UP",
                "service", "execution-layer-products",
                "plugin", plugin.getClass().getSimpleName()));
    }
}
