package com.vnova.execution.plugin;

import java.util.HashMap;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.vnova.execution.plugin.impl.FakeProductCatalogPlugin;
import com.vnova.execution.plugin.impl.ShopifyProductCatalogPlugin;

/**
 * Plugin manager using registry pattern.
 * Supports multiple concurrent plugin implementations for tenant-aware routing.
 */
@Component("executionPluginManager")
public class PluginManager {
    
    private final Map<PluginType, ProductCatalogPlugin> pluginRegistry;
    
    public PluginManager(FakeProductCatalogPlugin fakePlugin, 
                         ShopifyProductCatalogPlugin shopifyPlugin) {
        this.pluginRegistry = new HashMap<>();
        
        // Register all available plugins
        pluginRegistry.put(PluginType.FAKE, fakePlugin);
        pluginRegistry.put(PluginType.SHOPIFY, shopifyPlugin);
    }
    
    /**
     * Retrieve plugin by type.
     * 
     * @param pluginType the plugin type to retrieve
     * @return the corresponding plugin implementation
     * @throws IllegalArgumentException if plugin type is not registered
     */
    public ProductCatalogPlugin getPlugin(PluginType pluginType) {
        ProductCatalogPlugin plugin = pluginRegistry.get(pluginType);
        if (plugin == null) {
            throw new IllegalArgumentException("Plugin not registered: " + pluginType);
        }
        return plugin;
    }
    
    /**
     * Get default plugin (FAKE for testing/development)
     */
    public ProductCatalogPlugin getDefaultPlugin() {
        return getPlugin(PluginType.FAKE);
    }
}
