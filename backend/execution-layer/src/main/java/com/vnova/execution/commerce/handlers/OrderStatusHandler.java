package com.vnova.execution.commerce.handlers;

import com.vnova.execution.commerce.model.OrderStatusRequest;
import com.vnova.execution.commerce.model.OrderStatusResponse;
import com.vnova.execution.commerce.plugin.OrderPlugin;
import com.vnova.execution.commerce.plugin.OrderPluginManager;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

/**
 * Execution Layer service for ORDER_STATUS operations.
 * 
 * ✓ INDEPENDENT: Depends ONLY on OrderPlugin interface, not fake implementation
 * ✓ DECOUPLED: Does not import Core Platform dependencies
 * ✓ PLUGIN ROUTING: OrderPlugin routing managed by OrderPluginManager based on configuration
 * 
 * Refactored from PluginActionHandler pattern to pure service component
 * to eliminate dependency on Core Platform's handler interfaces.
 */
@Slf4j
@Service
public class OrderStatusHandler {

    private final OrderPluginManager orderPluginManager;

    public OrderStatusHandler(OrderPluginManager orderPluginManager) {
        this.orderPluginManager = orderPluginManager;
    }

    /**
     * Get order status.
     */
    public Mono<OrderStatusResponse> getOrderStatus(String orderId) {
        log.info("Querying status for order: {}", orderId);
        
        OrderPlugin orderPlugin = orderPluginManager.getDefaultPlugin();
        return orderPlugin.getOrderStatus(new OrderStatusRequest(orderId))
            .doOnNext(statusResponse -> log.debug("Order status retrieved: orderId={}, status={}", orderId, statusResponse.getStatus()));
    }
}
