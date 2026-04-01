package com.vnova.execution.plugin;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.vnova.execution.plugin.model.Product;

/**
 * Execution gateway for product catalog operations.
 * Acts as a facade providing tenant-aware routing to appropriate plugin.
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
    
    public ProductExecutionGateway(PluginManager pluginManager) {
        this.pluginManager = pluginManager;
    }
    
    /**
     * Get all products for current tenant context.
     * Currently uses default (FAKE) plugin; route by tenant in future.
     */
    public List<Product> getAllProducts() {
        return pluginManager.getDefaultPlugin().getAllProducts();
    }
    
    /**
     * Get product by ID for current tenant context.
     */
    public Optional<Product> getProductById(String productId) {
        return pluginManager.getDefaultPlugin().getProductById(productId);
    }
    
    /**
     * Get products by category for current tenant context.
     */
    public List<Product> getProductsByCategory(String category) {
        return pluginManager.getDefaultPlugin().getProductsByCategory(category);
    }
    
    /**
     * Search products for current tenant context.
     */
    public List<Product> searchProducts(String query) {
        return pluginManager.getDefaultPlugin().searchProducts(query);
    }
}
