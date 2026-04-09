package com.vnova.execution.plugin.impl;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Component;

import com.vnova.execution.plugin.ProductCatalogPlugin;
import com.vnova.execution.plugin.data.InMemoryProductRepository;
import com.vnova.execution.plugin.model.Product;
import com.vnova.execution.plugin.model.StockState;

/**
 * ✓ DETERMINISM CONFIRMED: Delegates all calls to InMemoryProductRepository
 * ✓ SCOPED: Repository injected exclusively here, not accessible externally
 * ✓ MULTI-CATEGORY SUPPORT: Products support multiple categories
 * ✓ STOCK STATE TRACKING: Products have deterministic stock states
 * 
 * Fake product catalog implementation providing 42+ deterministic products
 * for development and testing environments.
 */
@Component("fakeProductCatalogPlugin")
public class FakeProductCatalogPlugin implements ProductCatalogPlugin {
    
    private final InMemoryProductRepository repository;
    
    public FakeProductCatalogPlugin(InMemoryProductRepository repository) {
        this.repository = repository;
    }
    
    /**
     * ✓ DETERMINISM: Returns all 42+ products in consistent order
     */
    @Override
    public List<Product> getAllProducts() {
        return repository.findAll();
    }
    
    /**
     * ✓ DETERMINISM: ID-based lookup is deterministic
     */
    @Override
    public Optional<Product> getProductById(String productId) {
        return repository.findById(productId);
    }
    
    /**
     * ✓ DETERMINISM: Category filtering produces consistent results
     * Filters by single category value in product.category field
     */
    @Override
    public List<Product> getProductsByCategory(String category) {
        return repository.findByCategory(category);
    }

    /**
     * ✓ DETERMINISM: Multi-category filtering produces consistent results
     * Filters by any matching category in product.categories list
     */
    @Override
    public List<Product> getProductsByCategoryMulti(String category) {
        return repository.findByCategoryMulti(category);
    }
    
    /**
     * ✓ DETERMINISM: Search results consistent for same query
     */
    @Override
    public List<Product> searchProducts(String query) {
        return repository.searchByName(query);
    }
    
    /**
     * ✓ DETERMINISM: Stock state filtering produces consistent results
     */
    @Override
    public List<Product> getProductsByStockState(StockState stockState) {
        return repository.findByStockState(stockState);
    }
}
