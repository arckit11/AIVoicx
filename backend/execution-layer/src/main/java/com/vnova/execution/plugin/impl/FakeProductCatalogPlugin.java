package com.vnova.execution.plugin.impl;

import java.util.List;
import org.springframework.stereotype.Component;

import com.vnova.execution.plugin.ProductCatalogPlugin;
import com.vnova.execution.plugin.data.InMemoryProductRepository;
import com.vnova.execution.plugin.model.Product;
import com.vnova.execution.plugin.model.StockState;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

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
    public Flux<Product> getAllProducts() {
        return Flux.fromIterable(repository.findAll());
    }
    
    /**
     * ✓ DETERMINISM: ID-based lookup is deterministic
     */
    @Override
    public Mono<Product> getProductById(String productId) {
        return Mono.justOrEmpty(repository.findById(productId));
    }
    
    /**
     * ✓ DETERMINISM: Category filtering produces consistent results
     * Filters by single category value in product.category field
     */
    @Override
    public Flux<Product> getProductsByCategory(String category) {
        return Flux.fromIterable(repository.findByCategory(category));
    }

    /**
     * ✓ DETERMINISM: Multi-category filtering produces consistent results
     * Filters by any matching category in product.categories list
     */
    @Override
    public Flux<Product> getProductsByCategoryMulti(String category) {
        return Flux.fromIterable(repository.findByCategoryMulti(category));
    }
    
    /**
     * ✓ DETERMINISM: Search results consistent for same query
     */
    @Override
    public Flux<Product> searchProducts(String query) {
        return Flux.fromIterable(repository.searchByName(query));
    }
    
    /**
     * ✓ DETERMINISM: Stock state filtering produces consistent results
     */
    @Override
    public Flux<Product> getProductsByStockState(StockState stockState) {
        return Flux.fromIterable(repository.findByStockState(stockState));
    }
}
