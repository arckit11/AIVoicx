package com.vnova.execution.commerce.handlers;

import com.vnova.execution.commerce.model.OrderStatusRequest;
import com.vnova.execution.commerce.model.OrderStatusResponse;
import com.vnova.execution.commerce.plugin.OrderPlugin;
import com.vnova.execution.commerce.plugin.OrderPluginManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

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
@Service
public class OrderStatusHandler {

    
    private static final Logger log = LoggerFactory.getLogger(OrderStatusHandler.class);
private final OrderPluginManager orderPluginManager;

    public OrderStatusHandler(OrderPluginManager orderPluginManager) {
        this.orderPluginManager = orderPluginManager;
    }

    /**
     * Get order status.
     */
    public OrderStatusResponse getOrderStatus(String orderId) {
        log.info("Querying status for order: {}", orderId);
        
        OrderPlugin orderPlugin = orderPluginManager.getDefaultPlugin();
        OrderStatusResponse statusResponse = orderPlugin.getOrderStatus(new OrderStatusRequest(orderId));
        
        log.debug("Order status retrieved: orderId={}, status={}", orderId, statusResponse.getStatus());
        
        return statusResponse;
    }
}
