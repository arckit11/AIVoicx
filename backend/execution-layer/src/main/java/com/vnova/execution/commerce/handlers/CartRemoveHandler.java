package com.vnova.execution.commerce.handlers;

import org.springframework.stereotype.Service;

import com.vnova.execution.commerce.model.CartRequest;
import com.vnova.execution.commerce.model.CartResponse;
import com.vnova.execution.commerce.plugin.CartPlugin;
import com.vnova.execution.commerce.plugin.CartPluginManager;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Execution Layer service for CART_REMOVE operations.
 * 
 * ✓ INDEPENDENT: Depends ONLY on CartPlugin interface, not fake implementation
 * ✓ DECOUPLED: Does not import Core Platform dependencies
 * ✓ PLUGIN ROUTING: CartPlugin routing managed by CartPluginManager based on configuration
 * 
 * Refactored from PluginActionHandler pattern to pure service component
 * to eliminate dependency on Core Platform's handler interfaces.
 */
@Service
public class CartRemoveHandler {

    
    private static final Logger log = LoggerFactory.getLogger(CartRemoveHandler.class);
private final CartPluginManager cartPluginManager;

    public CartRemoveHandler(CartPluginManager cartPluginManager) {
        this.cartPluginManager = cartPluginManager;
    }

    /**
     * Remove item from cart.
     */
    public CartResponse removeFromCart(String sessionId, String skuId) {
        log.info("Removing from cart - session: {}, sku: {}", sessionId, skuId);
        
        CartPlugin cartPlugin = cartPluginManager.getDefaultPlugin();
        CartResponse cartResponse = cartPlugin.removeFromCart(new CartRequest(sessionId, skuId, null));
        
        log.debug("Cart response: total_items={}, message={}", 
                  cartResponse.getTotalItems(),
                  cartResponse.getMessage());
        
        return cartResponse;
    }
}
