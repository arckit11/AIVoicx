package com.vnova.execution.commerce.plugin;

import com.vnova.execution.commerce.model.OrderCreateRequest;
import com.vnova.execution.commerce.model.OrderCreateResponse;
import com.vnova.execution.commerce.model.OrderStatusRequest;
import com.vnova.execution.commerce.model.OrderStatusResponse;

import reactor.core.publisher.Mono;

/**
 * Plugin contract for order operations.
 * Enables multi-tenant, multi-provider order integration (fake, real, etc).
 * 
 * ✓ IDEMPOTENT: Multiple calls with same request should produce identifiable results
 * ✓ VALIDATED: All inputs must be validated before processing (see method JavaDoc)
 * ✓ CONSISTENT: Error codes and response structures must be predictable
 * ✓ TRACEABLE: All responses should include timestamp and correlation context
 * 
 * REAL IMPLEMENTATION REQUIREMENTS:
 * 1. Database Persistence: Orders must persist to database with transaction safety
 * 2. Payment Processing: Integrate with payment gateway using paymentToken
 * 3. Order Numbering: Generate unique, incrementing order IDs (not UUIDs)
 * 4. Status Workflow: Implement state machine (PENDING → CONFIRMED → SHIPPED → DELIVERED)
 * 5. Error Handling: Return appropriate error codes (validation failures, payment failures, etc)
 * 6. Concurrency: Handle concurrent order creation safely
 * 7. Audit: Log all order state changes with timestamps
 */
public interface OrderPlugin {

    /**
     * Retrieve order status.
     * 
     * CONTRACT:
     * - Input: OrderStatusRequest with valid orderId (mandatory, non-empty)
     * - Output: OrderStatusResponse with current status and timeline
     * - Error: ItemNotFoundException if order does not exist
     * 
     * REAL IMPL NOTES:
     * - Query database for order by orderId
     * - Return complete order state including payment status
     * - Include estimated delivery date if applicable
     * - Return timeline of all status changes with timestamps
     * - Should support optional fields (estimated_delivery may be null)
     * 
     * @param request Order status request (validated before call)
     * @return Order status response with current state and timeline
     * @throws ItemNotFoundException if order not found
     */
    Mono<OrderStatusResponse> getOrderStatus(OrderStatusRequest request);

    /**
     * Create a new order.
     * 
     * CONTRACT:
     * - Input: OrderCreateRequest with:
     *   * checkoutSessionId: session identifier (mandatory, non-empty)
     *   * paymentToken: payment processor token matching pattern (tok_|test_)[a-zA-Z0-9]{8,}
     * - Output: OrderCreateResponse with:
     *   * orderId: newly created unique order ID
     *   * status: initial status (typically "PENDING")
     *   * createdAt: server timestamp of creation
     * - Error: IllegalArgumentException if payment token invalid
     * 
     * REAL IMPL NOTES:
     * - Validate payment token format STRICTLY
     * - Call payment gateway API with token
     * - On payment success: persist order to database
     * - Generate unique order ID (monotonically increasing preferred over UUID)
     * - Return response immediately after database commit
     * - On payment failure: throw IllegalArgumentException or PaymentFailedException
     * - Should be idempotent: same session ID should not create duplicate orders
     * - Must handle concurrent requests safely
     * - Calculate order total from cart (not provided in this request)
     * 
     * @param request Order creation request with session ID and payment token
     * @return Order creation response with new order details
     * @throws IllegalArgumentException if payment token invalid
     * @throws RuntimeException if payment fails or database error
     */
    Mono<OrderCreateResponse> createOrder(OrderCreateRequest request);

    /**
     * Admin override: Set order status to specific value (bypass normal workflow).
     * 
     * ADMIN OPERATION: Used by administrators to manually override order status for testing/corrections.
     * FAKE IMPLEMENTATION: Stores override state and returns overridden status on next query.
     * REAL IMPLEMENTATION: May update database, write audit log, send notifications.
     * 
     * @param orderId Order identifier
     * @param statusValue New status value (e.g., "PENDING", "SHIPPED", "DELIVERED")
     */
    void setOverride(String orderId, String statusValue);

    /**
     * Admin override: Clear any manual status override and restore to deterministic state.
     * 
     * ADMIN OPERATION: Used by administrators to reset overridden orders back to normal.
     * FAKE IMPLEMENTATION: Removes override state, status returns to deterministic value.
     * REAL IMPLEMENTATION: May clear override flag in database, write audit log.
     * 
     * @param orderId Order identifier to clear override for
     */
    void clearOverride(String orderId);
}
