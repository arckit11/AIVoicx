package com.vnova.execution.plugin;

import java.util.List;

import com.vnova.execution.plugin.model.Product;
import com.vnova.execution.plugin.model.StockState;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Contract for product catalog implementations.
 * Enables multi-tenant, multi-provider ecommerce integration.
 * Supports category and stock state filtering.
 * 
 * ✓ DETERMINISTIC: Repeated queries return identical results (for testing)
 * ✓ STRUCTURED: All responses follow consistent data model
 * ✓ FILTERABLE: Support category, stock state, and search filtering
 * ✓ NO AI/RANKING: No intelligent filtering, sorting, or personalization
 * 
 * REAL IMPLEMENTATION REQUIREMENTS:
 * 1. Data Source: Fetch from database or external product API
 * 2. Caching: May cache catalog (invalidate on updates)
 * 3. Stock Status: Calculate deterministically from stock_quantity field
 * 4. Multi-Category: Each product may have multiple category tags
 * 5. Currency: All prices in same currency (no conversion)
 * 6. Availability: Only return currently available products (or include status)
 * 7. Search: Full-text search across name and description (no ranking)
 */
public interface ProductCatalogPlugin {
    
    /**
     * Retrieve all products from the catalog.
     * 
     * CONTRACT:
     * - Consistency: Repeated calls return same products (deterministic)
     * - Ordering: Products returned in consistent order (not randomized)
     * - No Filtering: Raw catalog without filters
     * 
     * REAL IMPL NOTES:
     * - Query database or external API for all active products
     * - Sort by productId for consistency (not by rating/sales)
     * - Cache if appropriate (with invalidation strategy)
     * 
     * @return All products in consistent order
     */
    Flux<Product> getAllProducts();
    
    /**
     * Retrieve a specific product by ID.
     * 
     * CONTRACT:
     * - Input: productId (product identifier)
     * - Output: Optional.empty() if not found (not null)
     * 
     * REAL IMPL NOTES:
     * - Perform exact ID lookup
     * - Return single Product with all details
     * 
     * @param productId Unique product identifier
     * @return Optional containing Product or empty if not found
     */
    Mono<Product> getProductById(String productId);
    
    /**
     * Retrieve all products in a specific category.
     * 
     * CONTRACT:
     * - Input: category (primary category name, e.g., "Electronics")
     * - Consistency: Same category always returns same products
     * - Ordering: Consistent order (not ranked by relevance)
     * 
     * REAL IMPL NOTES:
     * - Filter by 'category' field (primary category)
     * - Case-sensitive or insensitive (specify in documentation)
     * - Return empty list if category not found (no error)
     * 
     * @param category Primary category name
     * @return Products matching category in deterministic order
     */
    Flux<Product> getProductsByCategory(String category);
    
    /**
     * Retrieve all products matching any of the categories (many-to-many).
     * Filters by product.categories list (multi-category support).
     */
    Flux<Product> getProductsByCategoryMulti(String category);
    
    /**
     * Search products by name or description.
     */
    Flux<Product> searchProducts(String query);
    
    /**
     * Retrieve all products with a specific stock state.
     */
    Flux<Product> getProductsByStockState(StockState stockState);
}
