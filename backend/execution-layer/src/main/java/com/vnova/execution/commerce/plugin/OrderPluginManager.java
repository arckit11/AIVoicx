package com.vnova.execution.commerce.plugin;

import java.util.HashMap;
import java.util.Map;

import org.springframework.stereotype.Component;

/**
 * Plugin manager for order operations using registry pattern.
 * Supports multiple concurrent plugin implementations for config-driven routing.
 */
@Component("orderPluginManager")
public class OrderPluginManager {
    
    private final Map<CommercePluginType, OrderPlugin> pluginRegistry;

    public OrderPluginManager(OrderPlugin fakeOrderPlugin) {
        this.pluginRegistry = new HashMap<>();
        
        // Register available order plugins
        pluginRegistry.put(CommercePluginType.FAKE, fakeOrderPlugin);
    }

    /**
     * Retrieve plugin by type.
     * 
     * @param pluginType the plugin type to retrieve
     * @return the corresponding plugin implementation
     * @throws IllegalArgumentException if plugin type is not registered
     */
    public OrderPlugin getPlugin(CommercePluginType pluginType) {
        OrderPlugin plugin = pluginRegistry.get(pluginType);
        if (plugin == null) {
            throw new IllegalArgumentException("Order plugin not registered: " + pluginType);
        }
        return plugin;
    }

    /**
     * Get default plugin (FAKE for testing/development).
     */
    public OrderPlugin getDefaultPlugin() {
        return getPlugin(CommercePluginType.FAKE);
    }
}
