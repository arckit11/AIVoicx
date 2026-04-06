package com.vnova.execution.commerce.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;

/**
 * Response after creating an order.
 */
public class OrderCreateResponse {
    @JsonProperty("order_id")
    private String orderId;

    @JsonProperty("checkout_session_id")
    private String checkoutSessionId;

    @JsonProperty("status")
    private String status;

    @JsonProperty("created_at")
    private Instant createdAt;

    @JsonProperty("message")
    private String message;

    public OrderCreateResponse() {
    }

    public OrderCreateResponse(String orderId, String checkoutSessionId, String status, 
                              Instant createdAt, String message) {
        this.orderId = orderId;
        this.checkoutSessionId = checkoutSessionId;
        this.status = status;
        this.createdAt = createdAt;
        this.message = message;
    }

    public String getOrderId() {
        return orderId;
    }

    public void setOrderId(String orderId) {
        this.orderId = orderId;
    }

    public String getCheckoutSessionId() {
        return checkoutSessionId;
    }

    public void setCheckoutSessionId(String checkoutSessionId) {
        this.checkoutSessionId = checkoutSessionId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
