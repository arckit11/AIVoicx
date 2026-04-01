package com.vnova.core.commerce.model;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Response payload confirming a manual order status override.
 */
public class OverrideResponseModel {

    @JsonProperty("order_id")
    private String orderId;

    @JsonProperty("status")
    private OrderStatus status;

    @JsonProperty("message")
    private String message;

    public OverrideResponseModel() {
    }

    public OverrideResponseModel(String orderId, OrderStatus status, String message) {
        this.orderId = orderId;
        this.status = status;
        this.message = message;
    }

    public String getOrderId() {
        return orderId;
    }

    public void setOrderId(String orderId) {
        this.orderId = orderId;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public void setStatus(OrderStatus status) {
        this.status = status;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
