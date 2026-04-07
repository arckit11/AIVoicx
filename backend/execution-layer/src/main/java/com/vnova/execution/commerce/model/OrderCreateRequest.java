package com.vnova.execution.commerce.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * Request to create an order.
 * 
 * ✓ CONTRACT VALIDATED: All fields are required and follow strict patterns
 * ✓ PAYMENT TOKEN: Must match (tok_|test_)[a-zA-Z0-9]{8,} pattern
 * ✓ SESSION ID: Must not be blank
 */
public class OrderCreateRequest {
    @NotBlank(message = "Checkout session ID is required")
    private String checkoutSessionId;
    
    @NotBlank(message = "Payment token is required")
    @Pattern(
        regexp = "^(tok_|test_)[a-zA-Z0-9]{8,}$",
        message = "Payment token format invalid: must start with 'tok_' or 'test_' followed by alphanumeric"
    )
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
