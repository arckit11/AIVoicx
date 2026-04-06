package com.vnova.execution.commerce.plugin;

import java.util.HashMap;
import java.util.Map;

import org.springframework.stereotype.Component;

/**
 * Plugin manager for cart operations using registry pattern.
 * Supports multiple concurrent plugin implementations for config-driven routing.
 */
@Component("cartPluginManager")
public class CartPluginManager {
    
    private final Map<CommercePluginType, CartPlugin> pluginRegistry;

    public CartPluginManager(CartPlugin fakeCartPlugin) {
        this.pluginRegistry = new HashMap<>();
        
        // Register available cart plugins
        pluginRegistry.put(CommercePluginType.FAKE, fakeCartPlugin);
    }

    /**
     * Retrieve plugin by type.
     * 
     * @param pluginType the plugin type to retrieve
     * @return the corresponding plugin implementation
     * @throws IllegalArgumentException if plugin type is not registered
     */
    public CartPlugin getPlugin(CommercePluginType pluginType) {
        CartPlugin plugin = pluginRegistry.get(pluginType);
        if (plugin == null) {
            throw new IllegalArgumentException("Cart plugin not registered: " + pluginType);
        }
        return plugin;
    }

    /**
     * Get default plugin (FAKE for testing/development).
     */
    public CartPlugin getDefaultPlugin() {
        return getPlugin(CommercePluginType.FAKE);
    }
}
