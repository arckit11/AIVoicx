package com.vnova.execution.commerce.handlers;

import org.springframework.stereotype.Service;

import com.vnova.execution.commerce.model.CartRequest;
import com.vnova.execution.commerce.model.CartResponse;
import com.vnova.execution.commerce.plugin.CartPlugin;
import com.vnova.execution.commerce.plugin.CartPluginManager;

import lombok.extern.slf4j.Slf4j;

/**
 * Execution Layer service for CART_ADD operations.
 * 
 * ✓ INDEPENDENT: Depends ONLY on CartPlugin interface, not fake implementation
 * ✓ DECOUPLED: Does not import Core Platform dependencies
 * ✓ PLUGIN ROUTING: CartPlugin routing managed by CartPluginManager based on configuration
 * 
 * Refactored from PluginActionHandler pattern to pure service component
 * to eliminate dependency on Core Platform's handler interfaces.
 */
@Slf4j
@Service
public class CartAddHandler {

    private final CartPluginManager cartPluginManager;

    public CartAddHandler(CartPluginManager cartPluginManager) {
        this.cartPluginManager = cartPluginManager;
    }

    /**
     * Add item to cart.
     */
    public CartResponse addToCart(String sessionId, String skuId, int quantity) {
        log.info("Adding to cart - session: {}, sku: {}, quantity: {}", sessionId, skuId, quantity);
        
        CartPlugin cartPlugin = cartPluginManager.getDefaultPlugin();
        CartResponse cartResponse = cartPlugin.addToCart(new CartRequest(sessionId, skuId, quantity));
        
        log.debug("Cart response: items={}, total={}", 
                  cartResponse.getTotalItems() != null ? cartResponse.getTotalItems() : 0,
                  cartResponse.getTotal());
        
        return cartResponse;
    }
}

