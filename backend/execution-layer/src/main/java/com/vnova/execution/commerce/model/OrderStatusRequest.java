package com.vnova.execution.commerce.model;

/**
 * Request to retrieve order status.
 */
public class OrderStatusRequest {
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
