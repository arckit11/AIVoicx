package com.vnova.execution.plugin.impl;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Component;

import com.vnova.execution.plugin.ProductCatalogPlugin;
import com.vnova.execution.plugin.data.InMemoryProductRepository;
import com.vnova.execution.plugin.model.Product;

/**
 * ✓ DETERMINISM CONFIRMED: Delegates all calls to InMemoryProductRepository
 * ✓ SCOPED: Repository injected exclusively here, not accessible externally
 * 
 * Fake product catalog implementation providing 42 deterministic products
 * for development and testing environments.
 */
@Component
public class FakeProductCatalogPlugin implements ProductCatalogPlugin {
    
    private final InMemoryProductRepository repository;
    
    public FakeProductCatalogPlugin(InMemoryProductRepository repository) {
        this.repository = repository;
    }
    
    /**
     * ✓ DETERMINISM: Returns all 42 products in consistent order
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
     */
    @Override
    public List<Product> getProductsByCategory(String category) {
        return repository.findByCategory(category);
    }
    
    /**
     * ✓ DETERMINISM: Search results consistent for same query
     */
    @Override
    public List<Product> searchProducts(String query) {
        return repository.searchByName(query);
    }
}
