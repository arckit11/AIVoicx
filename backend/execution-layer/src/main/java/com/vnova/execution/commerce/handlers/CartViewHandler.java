package com.vnova.execution.commerce.handlers;

import org.springframework.stereotype.Service;

import com.vnova.execution.commerce.model.CartResponse;
import com.vnova.execution.commerce.plugin.CartPlugin;
import com.vnova.execution.commerce.plugin.CartPluginManager;

import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Mono;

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
@Slf4j
@Service
public class CartViewHandler {

    private final CartPluginManager cartPluginManager;

    public CartViewHandler(CartPluginManager cartPluginManager) {
        this.cartPluginManager = cartPluginManager;
    }

    /**
     * View cart contents.
     */
    public Mono<CartResponse> viewCart(String sessionId) {
        log.info("Viewing cart - session: {}", sessionId);
        
        CartPlugin cartPlugin = cartPluginManager.getDefaultPlugin();
        return cartPlugin.viewCart(sessionId)
            .doOnNext(cartResponse -> log.debug("Cart view: total_items={}", cartResponse.getTotalItems()));
    }
}
