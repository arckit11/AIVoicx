package com.vnova.core.commerce.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.vnova.execution.plugin.ProductExecutionGateway;
import com.vnova.execution.plugin.model.Product;

import reactor.core.publisher.Mono;
import reactor.core.publisher.Flux;

/**
 * REST API controller for product catalog operations.
 * Provides endpoints for browsing, searching, and filtering products.
 */
@RestController(value = "coreProductController")
@RequestMapping("/api/v1/products")
public class ProductController {
    
    private final ProductExecutionGateway productGateway;
    
    public ProductController(ProductExecutionGateway productGateway) {
        this.productGateway = productGateway;
    }
    
    /**
     * GET /api/v1/products
     * Retrieve all products
     */
    @GetMapping
    public Flux<Product> getAllProducts() {
        return productGateway.getAllProducts();
    }
    
    /**
     * GET /api/v1/products/{productId}
     * Retrieve a specific product by ID
     */
    @GetMapping("/{productId}")
    public Mono<ResponseEntity<Product>> getProductById(@PathVariable String productId) {
        return productGateway.getProductById(productId)
                .map(ResponseEntity::ok)
                .defaultIfEmpty(ResponseEntity.notFound().build());
    }
    
    /**
     * GET /api/v1/products/category/{category}
     * Retrieve all products in a category
     */
    @GetMapping("/category/{category}")
    public Flux<Product> getProductsByCategory(@PathVariable String category) {
        return productGateway.getProductsByCategory(category);
    }
    
    /**
     * GET /api/v1/products/search?q=query
     * Search products by name or description
     */
    @GetMapping("/search")
    public Flux<Product> searchProducts(@RequestParam(name = "q") String query) {
        return productGateway.searchProducts(query);
    }
}
