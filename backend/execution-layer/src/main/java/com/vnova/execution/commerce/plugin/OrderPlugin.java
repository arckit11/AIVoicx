package com.vnova.execution.commerce.plugin;

import com.vnova.execution.commerce.model.OrderCreateRequest;
import com.vnova.execution.commerce.model.OrderCreateResponse;
import com.vnova.execution.commerce.model.OrderStatusRequest;
import com.vnova.execution.commerce.model.OrderStatusResponse;

/**
 * Plugin contract for order operations.
 * Enables multi-tenant, multi-provider order integration (fake, real, etc).
 */
public interface OrderPlugin {

    /**
     * Retrieve order status.
     */
    OrderStatusResponse getOrderStatus(OrderStatusRequest request);

    /**
     * Create a new order.
     */
    OrderCreateResponse createOrder(OrderCreateRequest request);
}
