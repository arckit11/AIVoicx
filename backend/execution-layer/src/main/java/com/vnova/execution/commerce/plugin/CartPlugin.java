package com.vnova.execution.commerce.plugin;

import com.vnova.execution.commerce.model.Cart;
import com.vnova.execution.commerce.model.CartRequest;
import com.vnova.execution.commerce.model.CartResponse;

import reactor.core.publisher.Mono;

/**
 * Plugin contract for shopping cart operations.
 * Enables multi-tenant, multi-provider cart management (fake, in-memory, database-backed, etc).
 * 
 * ✓ SESSION ISOLATION: Each sessionId produces completely independent cart state
 * ✓ IMMEDIATE UPDATES: All operations return current state synchronously
 * ✓ CONSISTENCY: Same operations always produce same results (deterministic)
 * ✓ THREAD-SAFE: Concurrent access to same session must be handled safely
 * 
 * REAL IMPLEMENTATION REQUIREMENTS:
 * 1. Session Persistence: Store carts by sessionId (may be in-memory, Redis, or database)
 * 2. Expiration Policy: Carts should expire after configurable timeout (e.g., 24 hours)
 * 3. Price Accuracy: Fetch current prices from product catalog, not cached values
 * 4. Inventory Check: May optionally verify stock before add (fake implementation does not)
 * 5. Subtotal Calculation: Must use BigDecimal, never floating-point arithmetic
 * 6. Concurrency: Handle concurrent cart modifications safely (ConcurrentHashMap, locks, etc)
 * 7. Audit: Optionally log cart state changes for analytics
 */
public interface CartPlugin {

    /**
     * Create a new shopping cart.
     * 
     * @param customerId Customer identifier
     * @return New empty cart
     */
    Mono<Cart> createCart(String customerId);

    /**
     * Add item to cart.
     * 
     * CONTRACT:
     * - Duplicate adds MUST increment quantity (not create duplicate)
     * - Input validated before call
     * 
     * REAL IMPL NOTES:
     * - Check if item already in cart: increment quantity
     * - If new item: add to cart
     * - Recalculate total
     * - Return immediately with updated state
     * - Thread-safe session isolation
     * 
     * @param request Add to cart request
     * @return Updated cart response
     */
    Mono<CartResponse> addToCart(CartRequest request);

    /**
     * Remove item from cart.
     * 
     * CONTRACT:
     * - Remove completely (not decrement)
     * - If item doesn't exist: silently succeed (no-op)
     * 
     * REAL IMPL NOTES:
     * - Find and remove item
     * - Recalculate total
     * - Return updated state
     * 
     * @param request Remove from cart request
     * @return Updated cart response
     */
    Mono<CartResponse> removeFromCart(CartRequest request);

    /**
     * View current cart contents.
     * 
     * @param sessionId Cart session identifier
     * @return Current cart response
     */
    Mono<CartResponse> viewCart(String sessionId);

    /**
     * Get cart by ID.
     * 
     * @param cartId Cart identifier
     * @return Cart object or null if not found
     */
    Mono<Cart> getCart(String cartId);
}
