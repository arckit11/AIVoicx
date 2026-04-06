package com.vnova.execution.commerce.model;

/**
 * Request to create an order.
 */
public class OrderCreateRequest {
    private String checkoutSessionId;
    private String paymentToken;

    public OrderCreateRequest() {
    }

    public OrderCreateRequest(String checkoutSessionId, String paymentToken) {
        this.checkoutSessionId = checkoutSessionId;
        this.paymentToken = paymentToken;
    }

    public String getCheckoutSessionId() {
        return checkoutSessionId;
    }

    public void setCheckoutSessionId(String checkoutSessionId) {
        this.checkoutSessionId = checkoutSessionId;
    }

    public String getPaymentToken() {
        return paymentToken;
    }

    public void setPaymentToken(String paymentToken) {
        this.paymentToken = paymentToken;
    }
}
