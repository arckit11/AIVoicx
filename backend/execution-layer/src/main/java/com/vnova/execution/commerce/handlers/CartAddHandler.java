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
public class CartAddHandler {

    private static final Logger log = LoggerFactory.getLogger(CartAddHandler.class);

    private final CartPluginManager cartPluginManager;

    public CartAddHandler(CartPluginManager cartPluginManager) {
        this.cartPluginManager = cartPluginManager;
    }

    public Mono<CartResponse> addToCart(String sessionId, String skuId, int quantity) {
        log.info("Adding to cart - session: {}, sku: {}, quantity: {}", sessionId, skuId, quantity);

        CartPlugin cartPlugin = cartPluginManager.getDefaultPlugin();
        return cartPlugin.addToCart(new CartRequest(sessionId, skuId, quantity))
                .doOnNext(cartResponse -> log.debug("Cart response: items={}, total={}",
                        cartResponse.getTotalItems() != null ? cartResponse.getTotalItems() : 0,
                        cartResponse.getTotal()));
    }
}
