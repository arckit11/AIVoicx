package com.vnova.execution.commerce.handlers;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.vnova.execution.commerce.model.CartRequest;
import com.vnova.execution.commerce.model.CartResponse;
import com.vnova.execution.commerce.plugin.CartPlugin;
import com.vnova.execution.commerce.plugin.CartPluginManager;

import reactor.core.publisher.Mono;

@Service
public class CartRemoveHandler {

    private static final Logger log = LoggerFactory.getLogger(CartRemoveHandler.class);

    private final CartPluginManager cartPluginManager;

    public CartRemoveHandler(CartPluginManager cartPluginManager) {
        this.cartPluginManager = cartPluginManager;
    }

    public Mono<CartResponse> removeFromCart(String sessionId, String skuId) {
        log.info("Removing from cart - session: {}, sku: {}", sessionId, skuId);

        CartPlugin cartPlugin = cartPluginManager.getDefaultPlugin();
        return cartPlugin.removeFromCart(new CartRequest(sessionId, skuId, null))
                .doOnNext(cartResponse -> log.debug("Cart response: total_items={}, message={}",
                        cartResponse.getTotalItems(),
                        cartResponse.getMessage()));
    }
}
