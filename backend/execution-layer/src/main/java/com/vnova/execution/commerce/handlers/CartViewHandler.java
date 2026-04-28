package com.vnova.execution.commerce.handlers;

import org.springframework.stereotype.Service;

import com.vnova.execution.commerce.model.CartResponse;
import com.vnova.execution.commerce.plugin.CartPlugin;
import com.vnova.execution.commerce.plugin.CartPluginManager;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Execution Layer service for CART_VIEW operations.
 * 
 * ✓ INDEPENDENT: Depends ONLY on CartPlugin interface, not fake implementation
 * ✓ DECOUPLED: Does not import Core Platform dependencies
 * ✓ PLUGIN ROUTING: CartPlugin routing managed by CartPluginManager based on configuration
 * 
 * Refactored from PluginActionHandler pattern to pure service component
 * to eliminate dependency on Core Platform's handler interfaces.
 */
@Service
public class CartViewHandler {

    
    private static final Logger log = LoggerFactory.getLogger(CartViewHandler.class);
private final CartPluginManager cartPluginManager;

    public CartViewHandler(CartPluginManager cartPluginManager) {
        this.cartPluginManager = cartPluginManager;
    }

    /**
     * View cart contents.
     */
    public CartResponse viewCart(String sessionId) {
        log.info("Viewing cart - session: {}", sessionId);
        
        CartPlugin cartPlugin = cartPluginManager.getDefaultPlugin();
        CartResponse cartResponse = cartPlugin.viewCart(sessionId);
        
        log.debug("Cart view: total_items={}", cartResponse.getTotalItems());
        
        return cartResponse;
    }
}
