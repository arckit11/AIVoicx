package com.vnova.execution.commerce.handlers;

import java.util.List;

import org.springframework.stereotype.Service;

import com.vnova.execution.plugin.ProductExecutionGateway;
import com.vnova.execution.plugin.model.Product;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Execution Layer service for CATALOG_SEARCH operations.
 * 
 * ✓ INDEPENDENT: Uses ProductExecutionGateway which routes to appropriate product plugin
 * ✓ DECOUPLED: Does not import Core Platform dependencies
 * ✓ PLUGIN ROUTING: Product plugin selection managed by ProductExecutionGateway
 * 
 * Refactored from PluginActionHandler pattern to pure service component
 * to eliminate dependency on Core Platform's handler interfaces.
 */
@Service
public class CatalogSearchHandler {

    
    private static final Logger log = LoggerFactory.getLogger(CatalogSearchHandler.class);
private final ProductExecutionGateway productGateway;

    public CatalogSearchHandler(ProductExecutionGateway productGateway) {
        this.productGateway = productGateway;
    }

    /**
     * Search products by query string.
     */
    public List<Product> searchProducts(String query) {
        log.info("Searching catalog with query: '{}'", query);
        
        List<Product> searchResults = productGateway.searchProducts(query);
        
        log.debug("Search returned {} products", searchResults.size());
        
        return searchResults;
    }
}
