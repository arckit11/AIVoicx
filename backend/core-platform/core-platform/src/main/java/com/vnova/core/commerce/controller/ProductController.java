package com.vnova.core.commerce.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.vnova.execution.plugin.ProductExecutionGateway;
import com.vnova.execution.plugin.model.Product;

/**
 * REST API controller for product catalog operations.
 * Provides endpoints for browsing, searching, and filtering products.
 */
@RestController(value = "coreProductController")
@RequestMapping("/api/v1/products")
@CrossOrigin(origins = {"http://localhost:5173", "http://localhost:5174", "http://localhost:5175", "http://localhost:5176", "http://localhost:5177", "http://localhost:3000"})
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
    public ResponseEntity<List<Product>> getAllProducts() {
        List<Product> products = productGateway.getAllProducts();
        return ResponseEntity.ok(products);
    }
    
    /**
     * GET /api/v1/products/{productId}
     * Retrieve a specific product by ID
     */
    @GetMapping("/{productId}")
    public ResponseEntity<Product> getProductById(@PathVariable String productId) {
        return productGateway.getProductById(productId)
            .map(ResponseEntity::ok)
            .orElseGet(() -> ResponseEntity.notFound().build());
    }
    
    /**
     * GET /api/v1/products/category/{category}
     * Retrieve all products in a category
     */
    @GetMapping("/category/{category}")
    public ResponseEntity<List<Product>> getProductsByCategory(@PathVariable String category) {
        List<Product> products = productGateway.getProductsByCategory(category);
        return ResponseEntity.ok(products);
    }
    
    /**
     * GET /api/v1/products/search?q=query
     * Search products by name or description
     */
    @GetMapping("/search")
    public ResponseEntity<List<Product>> searchProducts(@RequestParam(name = "q") String query) {
        List<Product> products = productGateway.searchProducts(query);
        return ResponseEntity.ok(products);
    }
}
