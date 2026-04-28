package com.vnova.execution.commerce.handlers;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.vnova.execution.commerce.model.OrderStatusRequest;
import com.vnova.execution.commerce.model.OrderStatusResponse;
import com.vnova.execution.commerce.plugin.OrderPlugin;
import com.vnova.execution.commerce.plugin.OrderPluginManager;

import reactor.core.publisher.Mono;

@Service
public class OrderStatusHandler {

    private static final Logger log = LoggerFactory.getLogger(OrderStatusHandler.class);

    private final OrderPluginManager orderPluginManager;

    public OrderStatusHandler(OrderPluginManager orderPluginManager) {
        this.orderPluginManager = orderPluginManager;
    }

    public Mono<OrderStatusResponse> getOrderStatus(String orderId) {
        log.info("Querying status for order: {}", orderId);

        OrderPlugin orderPlugin = orderPluginManager.getDefaultPlugin();
        return orderPlugin.getOrderStatus(new OrderStatusRequest(orderId))
                .doOnNext(statusResponse -> log.debug("Order status retrieved: orderId={}, status={}",
                        orderId, statusResponse.getStatus()));
    }
}
