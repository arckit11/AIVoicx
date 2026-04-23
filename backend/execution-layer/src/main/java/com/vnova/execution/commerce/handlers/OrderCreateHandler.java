package com.vnova.execution.commerce.handlers;

import com.vnova.execution.commerce.model.OrderCreateRequest;
import com.vnova.execution.commerce.model.OrderCreateResponse;
import com.vnova.execution.commerce.plugin.OrderPlugin;
import com.vnova.execution.commerce.plugin.OrderPluginManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Execution Layer service for ORDER_CREATE operations.
 * 
 * ✓ INDEPENDENT: Depends ONLY on OrderPlugin interface, not fake implementation
 * ✓ DECOUPLED: Does not import Core Platform dependencies
 * ✓ PLUGIN ROUTING: OrderPlugin routing managed by OrderPluginManager based on configuration
 * 
 * Refactored from PluginActionHandler pattern to pure service component
 * to eliminate dependency on Core Platform's handler interfaces.
 */
@Service
public class OrderCreateHandler {

    
    private static final Logger log = LoggerFactory.getLogger(OrderCreateHandler.class);
private final OrderPluginManager orderPluginManager;

    public OrderCreateHandler(OrderPluginManager orderPluginManager) {
        this.orderPluginManager = orderPluginManager;
    }

    /**
     * Create a new order.
     */
    public OrderCreateResponse createOrder(OrderCreateRequest request) {
        log.info("Creating order for checkout_session_id={}, payment_token={}",
                request.getCheckoutSessionId(), maskToken(request.getPaymentToken()));
        
        OrderPlugin orderPlugin = orderPluginManager.getDefaultPlugin();
        OrderCreateResponse createResponse = orderPlugin.createOrder(request);
        
        log.info("Order created: order_id={}, status={}", 
                 createResponse.getOrderId(), createResponse.getStatus());
        
        return createResponse;
    }

    private String maskToken(String token) {
        if (token == null || token.length() <= 8) {
            return "****";
        }
        return token.substring(0, 4) + "****" + token.substring(token.length() - 4);
    }
}
