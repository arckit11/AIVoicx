package com.vnova.execution.commerce.handlers;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.vnova.execution.commerce.model.OrderCreateRequest;
import com.vnova.execution.commerce.model.OrderCreateResponse;
import com.vnova.execution.commerce.plugin.OrderPlugin;
import com.vnova.execution.commerce.plugin.OrderPluginManager;

import reactor.core.publisher.Mono;

@Service
public class OrderCreateHandler {

    private static final Logger log = LoggerFactory.getLogger(OrderCreateHandler.class);

    private final OrderPluginManager orderPluginManager;

    public OrderCreateHandler(OrderPluginManager orderPluginManager) {
        this.orderPluginManager = orderPluginManager;
    }

    public Mono<OrderCreateResponse> createOrder(OrderCreateRequest request) {
        log.info("Creating order for checkout_session_id={}, payment_token={}",
                request.getCheckoutSessionId(), maskToken(request.getPaymentToken()));

        OrderPlugin orderPlugin = orderPluginManager.getDefaultPlugin();
        return orderPlugin.createOrder(request)
                .doOnNext(createResponse -> log.info("Order created: order_id={}, status={}",
                        createResponse.getOrderId(), createResponse.getStatus()));
    }

    private String maskToken(String token) {
        if (token == null || token.length() <= 8) {
            return "****";
        }
        return token.substring(0, 4) + "****" + token.substring(token.length() - 4);
    }
}
