package com.vnova.execution.commerce.controller;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.vnova.execution.plugin.PluginManager;
import com.vnova.execution.plugin.ProductCatalogPlugin;
import com.vnova.execution.plugin.model.Product;

import lombok.extern.slf4j.Slf4j;

/**
 * ProductController - Independent REST API for product catalog operations.
 * 
 * This controller is hosted in the execution-layer and can operate independently
 * of the Core Platform. It provides:
 * - List all products
 * - Get product by ID
 * - Filter products by category
 * - Search products by keyword
 * 
 * ✓ INDEPENDENT: No dependency on core-platform
 * ✓ CONFIGURATION-DRIVEN: Product plugin mode set via application.yml (FAKE/REAL/SHOPIFY)
 * ✓ DETERMINISTIC: Fake implementation guarantees reproducible results
 * 
 * Endpoints:
 * - GET /api/execution/products - List all products
 * - GET /api/execution/products/{id} - Get product by ID
 * - GET /api/execution/products/category/{category} - Filter by category
 * - GET /api/execution/products/search?q=keyword - Search products
 */
@Slf4j
@RestController(value = "executionProductController")
@RequestMapping("/api/execution/products")
public class ProductController {

    private final PluginManager pluginManager;

    @Autowired
    public ProductController(PluginManager pluginManager) {
        this.pluginManager = pluginManager;
    }

    /**
     * List all products from the configured catalog plugin.
     */
    @GetMapping
    public ResponseEntity<List<Product>> getAllProducts() {
        log.info("Fetching all products");
        ProductCatalogPlugin plugin = pluginManager.getDefaultPlugin();
        List<Product> products = plugin.getAllProducts();
        return ResponseEntity.ok(products);
    }

    /**
     * Get a product by ID.
     */
    @GetMapping("/{id}")
    public ResponseEntity<Product> getProductById(@PathVariable String id) {
        log.info("Fetching product by ID: {}", id);
        ProductCatalogPlugin plugin = pluginManager.getDefaultPlugin();
        Optional<Product> product = plugin.getProductById(id);
        
        if (product.isEmpty()) {
            log.warn("Product not found: {}", id);
            return ResponseEntity.notFound().build();
        }
        
        return ResponseEntity.ok(product.get());
    }

    /**
     * Filter products by category.
     */
    @GetMapping("/category/{category}")
    public ResponseEntity<List<Product>> getProductsByCategory(@PathVariable String category) {
        log.info("Fetching products in category: {}", category);
        ProductCatalogPlugin plugin = pluginManager.getDefaultPlugin();
        List<Product> products = plugin.getProductsByCategory(category);
        return ResponseEntity.ok(products);
    }

    /**
     * Search products by keyword.
     */
    @GetMapping("/search")
    public ResponseEntity<Map<String, Object>> searchProducts(
            @RequestParam(value = "q", required = false, defaultValue = "") String keyword,
            @RequestParam(value = "limit", required = false, defaultValue = "20") int limit) {
        
        log.info("Searching products with keyword: '{}', limit: {}", keyword, limit);
        
        ProductCatalogPlugin plugin = pluginManager.getDefaultPlugin();
        List<Product> allProducts = plugin.getAllProducts();
        
        // Filter by keyword if provided
        List<Product> results = allProducts.stream()
            .filter(p -> keyword.isEmpty() || 
                    p.getName().toLowerCase().contains(keyword.toLowerCase()) ||
                    (p.getDescription() != null && p.getDescription().toLowerCase().contains(keyword.toLowerCase())))
            .limit(limit)
            .toList();
        
        return ResponseEntity.ok(Map.of(
            "keyword", keyword,
            "total_matches", results.size(),
            "limit", limit,
            "products", results
        ));
    }

    /**
     * Health check endpoint for execution-layer product service.
     */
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
