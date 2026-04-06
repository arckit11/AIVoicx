package com.vnova.core.commerce.model;

import java.time.Instant;

/**
 * Represents a payment confirmation received from the payment gateway.
 *
 * <p>This model is used by the Core platform to verify that a payment was
 * successfully completed before creating an order. The payment gateway
 * (e.g., Stripe, Razorpay) sends this data to the backend via a callback
 * or webhook — it never passes through the voice/AI pipeline.</p>
 *
 * @param paymentId          unique payment identifier from the gateway
 * @param checkoutSessionId  the checkout session this payment belongs to
 * @param status             payment outcome
 * @param gatewayReference   reference ID from the payment provider
 * @param confirmedAt        timestamp of payment confirmation
 */
public record PaymentConfirmation(
        String paymentId,
        String checkoutSessionId,
        PaymentStatus status,
        String gatewayReference,
        Instant confirmedAt
) {
    /**
     * Payment outcome status.
     */
    public enum PaymentStatus {
        SUCCESS,
        FAILED,
        PENDING
    }
}
