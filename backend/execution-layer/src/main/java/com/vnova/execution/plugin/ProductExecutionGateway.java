package com.vnova.execution.plugin;

import java.util.List;
import org.springframework.stereotype.Service;

import com.vnova.execution.plugin.impl.FakeProductCatalogPlugin;
import com.vnova.execution.plugin.model.Product;
import com.vnova.execution.plugin.model.StockState;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Execution gateway for product catalog operations.
 * Acts as a facade providing tenant-aware routing to appropriate plugin.
 * ✓ EXTENDED: Now supports stock state filtering and multi-category support
 * 
 * Future multi-tenant extensions:
 * - Extract tenantId from SecurityContext
 * - Query tenant configuration for assigned plugin
 * - Route to appropriate plugin implementation
 * - Handle cross-tenant isolation
 */
@Service("executionProductGateway")
public class ProductExecutionGateway {
    
    private final PluginManager pluginManager;
    private final FakeProductCatalogPlugin fakeProductPlugin;
    
    public ProductExecutionGateway(PluginManager pluginManager, FakeProductCatalogPlugin fakeProductPlugin) {
        this.pluginManager = pluginManager;
        this.fakeProductPlugin = fakeProductPlugin;
    }
    
    /**
     * Get all products for current tenant context.
     * Currently uses default (FAKE) plugin; route by tenant in future.
     */
    public Flux<Product> getAllProducts() {
        return pluginManager.getDefaultPlugin().getAllProducts();
    }
    
    /**
     * Get product by ID for current tenant context.
     */
    public Mono<Product> getProductById(String productId) {
        return pluginManager.getDefaultPlugin().getProductById(productId);
    }
    
    /**
     * Get products by category for current tenant context.
     */
    public Flux<Product> getProductsByCategory(String category) {
        return pluginManager.getDefaultPlugin().getProductsByCategory(category);
    }
    
    /**
     * Get products by multiple category support for current tenant context.
     * ✓ EXTENDED: NEW - Filter by any matching category in product.categories list
     */
    public Flux<Product> getProductsByCategoryMulti(String category) {
        return fakeProductPlugin.getProductsByCategoryMulti(category);
    }
    
    /**
     * Search products for current tenant context.
     */
    public Flux<Product> searchProducts(String query) {
        return pluginManager.getDefaultPlugin().searchProducts(query);
    }
    
    /**
     * Get products by stock state for current tenant context.
     * ✓ EXTENDED: NEW - Filter by inventory status (IN_STOCK, LOW_STOCK, OUT_OF_STOCK)
     */
    public Flux<Product> getProductsByStockState(StockState stockState) {
        return pluginManager.getDefaultPlugin().getProductsByStockState(stockState);
    }
}
