package com.vnova.execution.plugin;

import java.util.List;
import java.util.Optional;

import com.vnova.execution.plugin.model.Product;

/**
 * Contract for product catalog implementations.
 * Enables multi-tenant, multi-provider ecommerce integration.
 */
public interface ProductCatalogPlugin {
    
    /**
     * Retrieve all products from the catalog.
     */
    List<Product> getAllProducts();
    
    /**
     * Retrieve a specific product by ID.
     */
    Optional<Product> getProductById(String productId);
    
    /**
     * Retrieve all products in a specific category.
     */
    List<Product> getProductsByCategory(String category);
    
    /**
     * Search products by name or description.
     */
    List<Product> searchProducts(String query);
}
