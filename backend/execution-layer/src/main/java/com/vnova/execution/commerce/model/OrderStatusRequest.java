package com.vnova.execution.commerce.model;

import jakarta.validation.constraints.NotBlank;

/**
 * Request to retrieve order status.
 * 
 * ✓ CONTRACT VALIDATED: Order ID is required and must not be empty
 */
public class OrderStatusRequest {
    @NotBlank(message = "Order ID is required")
    private String orderId;

    public OrderStatusRequest() {
    }

    public OrderStatusRequest(String orderId) {
        this.orderId = orderId;
    }

    public String getOrderId() {
        return orderId;
    }

    public void setOrderId(String orderId) {
        this.orderId = orderId;
    }
}
