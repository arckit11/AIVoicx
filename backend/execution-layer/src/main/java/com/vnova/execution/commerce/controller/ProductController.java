package com.vnova.execution.commerce.controller;

import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.vnova.execution.plugin.PluginManager;
import com.vnova.execution.plugin.ProductCatalogPlugin;
import com.vnova.execution.plugin.model.Product;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Deprecated
public class ProductController {

    private static final Logger log = LoggerFactory.getLogger(ProductController.class);

    private final PluginManager pluginManager;

    @Autowired
    public ProductController(PluginManager pluginManager) {
        this.pluginManager = pluginManager;
    }

    @GetMapping
    public Flux<Product> getAllProducts() {
        log.info("Fetching all products");
        ProductCatalogPlugin plugin = pluginManager.getDefaultPlugin();
        return plugin.getAllProducts();
    }

    @GetMapping("/{id}")
    public Mono<ResponseEntity<Product>> getProductById(@PathVariable String id) {
        log.info("Fetching product by ID: {}", id);
        ProductCatalogPlugin plugin = pluginManager.getDefaultPlugin();
        return plugin.getProductById(id)
                .map(ResponseEntity::ok)
                .switchIfEmpty(Mono.fromSupplier(() -> {
                    log.warn("Product not found: {}", id);
                    return ResponseEntity.notFound().build();
                }));
    }

    @GetMapping("/category/{category}")
    public Flux<Product> getProductsByCategory(@PathVariable String category) {
        log.info("Fetching products in category: {}", category);
        ProductCatalogPlugin plugin = pluginManager.getDefaultPlugin();
        return plugin.getProductsByCategory(category);
    }

    @GetMapping("/search")
    public Mono<ResponseEntity<Map<String, Object>>> searchProducts(
            @RequestParam(value = "q", required = false, defaultValue = "") String keyword,
            @RequestParam(value = "limit", required = false, defaultValue = "20") int limit) {

        log.info("Searching products with keyword: '{}', limit: {}", keyword, limit);

        ProductCatalogPlugin plugin = pluginManager.getDefaultPlugin();
        String normalizedKeyword = keyword.toLowerCase();

        return plugin.getAllProducts()
                .filter(p -> keyword.isEmpty()
                        || p.getName().toLowerCase().contains(normalizedKeyword)
                        || (p.getDescription() != null && p.getDescription().toLowerCase().contains(normalizedKeyword)))
                .take(limit)
                .collectList()
                .map(results -> ResponseEntity.ok(Map.of(
                        "keyword", keyword,
                        "total_matches", results.size(),
                        "limit", limit,
                        "products", results
                )));
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        ProductCatalogPlugin plugin = pluginManager.getDefaultPlugin();
        return ResponseEntity.ok(Map.of(
                "status", "UP",
                "service", "execution-layer-products",
                "plugin", plugin.getClass().getSimpleName()
        ));
    }
}
