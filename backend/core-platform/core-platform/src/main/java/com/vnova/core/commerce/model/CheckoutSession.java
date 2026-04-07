package com.vnova.core.commerce.model;

import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Represents a secure checkout session created by the Core platform.
 *
 * <p>The checkout session contains a reference URL that the client application
 * uses to open a secure payment interface (e.g., Stripe or Razorpay checkout page).
 * No sensitive payment data flows through the voice pipeline or AI agents.</p>
 *
 * @param checkoutSessionId unique identifier for this checkout session
 * @param sessionId         the user's current session
 * @param cartSummary       summary of cart items (item names, quantities, prices)
 * @param totalAmount       total payable amount
 * @param currency          currency code (e.g., "INR", "USD")
 * @param checkoutUrl       URL for the secure payment page
 * @param expiresAt         when this checkout session expires
 */
public record CheckoutSession(
        String checkoutSessionId,
        String sessionId,
        Map<String, Object> cartSummary,
        double totalAmount,
        String currency,
        String checkoutUrl,
        Instant expiresAt
) {
    /**
     * Compact constructor — defensively copies cartSummary.
     */
    public CheckoutSession {
        cartSummary = cartSummary == null || cartSummary.isEmpty()
                ? Map.of()
                : Collections.unmodifiableMap(new LinkedHashMap<>(cartSummary));
    }
}
