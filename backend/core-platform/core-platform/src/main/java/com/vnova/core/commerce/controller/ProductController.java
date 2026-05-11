package com.vnova.core.commerce.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.vnova.core.commerce.dto.ProductResponse;
import com.vnova.core.commerce.service.ProductService;

import reactor.core.publisher.Mono;
import reactor.core.publisher.Flux;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Core API - Product Catalog Controller
 * 
 * REST endpoints for product catalog operations.
 * 
 * Base URL: /api/v1/products
 * 
 * Architecture:
 * - Data Source: Database (NOT fake ecommerce API)
 * - Products are fetched from: commerce_schema.product
 * - Stock information from: commerce_schema.inventory
 * - Execution layer is NOT used for product fetching
 * 
 * Frontend calls this controller instead of execution layer for product data.
 */
@RestController
@RequestMapping("/api/v1/products")
public class ProductController {
    
    private final ProductService productService;
    
    public ProductController(ProductService productService) {
        this.productService = productService;
    }
    
    /**
     * GET /api/v1/products
     * 
     * Retrieve all products with stock information.
     * Returns all products from the database.
     * 
     * @return Flux of ProductResponse objects
     */
    @GetMapping
    public Flux<ProductResponse> getAllProducts(
            @RequestParam(value = "q", required = false) String q,
            @RequestParam(value = "category", required = false) String category,
            @RequestParam(value = "minPrice", required = false) BigDecimal minPrice,
            @RequestParam(value = "maxPrice", required = false) BigDecimal maxPrice,
            @RequestParam(value = "stock", required = false) String stock) {
        return productService.searchProducts(q, category, minPrice, maxPrice, stock);
    }
    
    /**
     * GET /api/v1/products/{id}
     * 
     * Retrieve a specific product by ID with stock information.
     * Returns 404 if product is not found.
     * 
     * @param id UUID of the product
     * @return ResponseEntity with ProductResponse or 404
     */
    @GetMapping("/{id}")
    public Mono<ResponseEntity<ProductResponse>> getProductById(@PathVariable String id) {
        try {
            UUID productId = UUID.fromString(id);
            return productService.getProductById(productId)
                    .map(ResponseEntity::ok)
                    .defaultIfEmpty(ResponseEntity.notFound().build());
        } catch (IllegalArgumentException e) {
            return Mono.just(ResponseEntity.badRequest().build());
        }
    }
    
    /**
     * GET /api/v1/products/search?q=query
     * 
     * Search products by name or description.
     * Supports partial matching and is case-insensitive.
     * 
     * @param q search query string (required)
     * @return Flux of matching ProductResponse objects
     */
    @GetMapping("/search")
    public Flux<ProductResponse> searchProducts(
            @RequestParam(value = "q", required = false) String q,
            @RequestParam(value = "category", required = false) String category,
            @RequestParam(value = "minPrice", required = false) BigDecimal minPrice,
            @RequestParam(value = "maxPrice", required = false) BigDecimal maxPrice,
            @RequestParam(value = "stock", required = false) String stock) {
        return productService.searchProducts(q, category, minPrice, maxPrice, stock);
    }
    
    /**
     * GET /api/v1/products/category/{category}
     * 
     * Retrieve all products in a specific category.
     * Category filtering is case-insensitive.
     * 
     * @param category the category name
     * @return Flux of ProductResponse objects in the category
     */
    @GetMapping("/category/{category}")
    public Flux<ProductResponse> getProductsByCategory(
            @PathVariable String category,
            @RequestParam(value = "q", required = false) String q,
            @RequestParam(value = "minPrice", required = false) BigDecimal minPrice,
            @RequestParam(value = "maxPrice", required = false) BigDecimal maxPrice,
            @RequestParam(value = "stock", required = false) String stock) {
        return productService.getProductsByCategory(category, q, minPrice, maxPrice, stock);
    }
}
