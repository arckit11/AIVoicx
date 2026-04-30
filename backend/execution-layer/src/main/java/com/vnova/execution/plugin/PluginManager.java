package com.vnova.execution.plugin;

import java.util.HashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.vnova.execution.plugin.impl.DatabaseProductCatalogPlugin;
import com.vnova.execution.plugin.impl.FakeProductCatalogPlugin;
import com.vnova.execution.plugin.impl.ShopifyProductCatalogPlugin;

/**
 * Plugin manager using registry pattern.
 * Supports multiple concurrent plugin implementations for tenant-aware routing.
 */
@Component("executionPluginManager")
public class PluginManager {

    private static final Logger log = LoggerFactory.getLogger(PluginManager.class);

    private final Map<PluginType, ProductCatalogPlugin> pluginRegistry;
    private final PluginType defaultPluginType;

    public PluginManager(
            FakeProductCatalogPlugin fakePlugin,
            DatabaseProductCatalogPlugin databasePlugin,
            ShopifyProductCatalogPlugin shopifyPlugin,
            @Value("${commerce.product-mode:FAKE}") String configuredProductMode) {
        this.pluginRegistry = new HashMap<>();

        pluginRegistry.put(PluginType.FAKE, fakePlugin);
        pluginRegistry.put(PluginType.REAL, databasePlugin);
        pluginRegistry.put(PluginType.SHOPIFY, shopifyPlugin);

        this.defaultPluginType = resolveDefaultPluginType(configuredProductMode);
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
        return getPlugin(defaultPluginType);
    }

    private PluginType resolveDefaultPluginType(String configuredProductMode) {
        try {
            PluginType pluginType = PluginType.fromCode(configuredProductMode);
            log.info("Configured default product plugin: {}", pluginType);
            return pluginType;
        } catch (IllegalArgumentException ex) {
            log.warn("Unknown commerce.product-mode='{}'. Falling back to FAKE.", configuredProductMode);
            return PluginType.FAKE;
        }
    }
}
