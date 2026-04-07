package com.vnova.execution.commerce.plugin;

import com.vnova.execution.commerce.model.CartRequest;
import com.vnova.execution.commerce.model.CartResponse;

/**
 * Plugin contract for cart operations.
 * Enables multi-tenant, multi-provider cart integration (fake, real, etc).
 */
public interface CartPlugin {

    /**
     * Add item to cart.
     */
    CartResponse addToCart(CartRequest request);

    /**
     * Remove item from cart.
     */
    CartResponse removeFromCart(CartRequest request);

    /**
     * View current cart.
     */
    CartResponse viewCart(String sessionId);
}
