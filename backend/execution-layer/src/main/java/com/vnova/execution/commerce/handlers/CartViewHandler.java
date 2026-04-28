package com.vnova.execution.commerce.handlers;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.vnova.execution.commerce.model.CartResponse;
import com.vnova.execution.commerce.plugin.CartPlugin;
import com.vnova.execution.commerce.plugin.CartPluginManager;

import reactor.core.publisher.Mono;

@Service
public class CartViewHandler {

    private static final Logger log = LoggerFactory.getLogger(CartViewHandler.class);

    private final CartPluginManager cartPluginManager;

    public CartViewHandler(CartPluginManager cartPluginManager) {
        this.cartPluginManager = cartPluginManager;
    }

    public Mono<CartResponse> viewCart(String sessionId) {
        log.info("Viewing cart - session: {}", sessionId);

        CartPlugin cartPlugin = cartPluginManager.getDefaultPlugin();
        return cartPlugin.viewCart(sessionId)
                .doOnNext(cartResponse -> log.debug("Cart view: total_items={}", cartResponse.getTotalItems()));
    }
}
