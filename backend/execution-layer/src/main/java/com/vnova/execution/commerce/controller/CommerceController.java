package com.vnova.execution.commerce.controller;

import com.vnova.execution.commerce.model.*;
import com.vnova.execution.commerce.plugin.CartPlugin;
import com.vnova.execution.commerce.plugin.CartPluginManager;
import com.vnova.execution.commerce.plugin.OrderPlugin;
import com.vnova.execution.commerce.plugin.OrderPluginManager;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * CommerceController - Independent REST API for commerce operations (orders and carts).
 * 
 * This controller is hosted in the execution-layer and can operate independently
 * of the Core Platform. It provides:
 * - Create orders with payment tokens
 * - Query order status
 * - Manage shopping carts
 * - Retrieve cart contents
 * 
 * ✓ INDEPENDENT: No dependency on core-platform
 * ✓ CONFIGURATION-DRIVEN: Order/Cart plugin mode set via application.yml (FAKE/REAL/SHOPIFY)
 * ✓ DETERMINISTIC: Fake implementation guarantees reproducible results
 * 
 * Endpoints:
 * - POST /api/execution/orders - Create order
 * - GET /api/execution/orders/{id}/status - Get order status
 * - POST /api/execution/carts - Create cart
 * - GET /api/execution/carts/{id} - Get cart
 * - POST /api/execution/carts/{id}/items - Add item to cart
 */
@Slf4j
@RestController
@RequestMapping("/api/execution")
public class CommerceController {

    private final OrderPluginManager orderPluginManager;
    private final CartPluginManager cartPluginManager;

    @Autowired
    public CommerceController(OrderPluginManager orderPluginManager, CartPluginManager cartPluginManager) {
        this.orderPluginManager = orderPluginManager;
        this.cartPluginManager = cartPluginManager;
    }

    /**
     * Create a new order.
     * 
     * Required fields:
     * - customerId: String
     * - paymentToken: String - Must match pattern (tok_|test_)[a-zA-Z0-9]{8,}
     * - items: List of order items
     */
    @PostMapping("/orders")
    public ResponseEntity<Map<String, Object>> createOrder(@RequestBody OrderCreateRequest request) {
        log.info("Creating order");
        
        try {
            OrderPlugin plugin = orderPluginManager.getDefaultPlugin();
            OrderCreateResponse response = plugin.createOrder(request);
            
            return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "order_id", response.getOrderId(),
                "checkout_session_id", response.getCheckoutSessionId(),
                "status", response.getStatus(),
                "created_at", response.getCreatedAt(),
                "message", response.getMessage()
            ));
        } catch (IllegalArgumentException e) {
            log.warn("Invalid order request: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of(
                "error", e.getMessage()
            ));
        }
    }

    /**
     * Get order status.
     */
    @GetMapping("/orders/{orderId}/status")
    public ResponseEntity<Map<String, Object>> getOrderStatus(@PathVariable String orderId) {
        log.info("Querying status for order: {}", orderId);
        
        OrderPlugin plugin = orderPluginManager.getDefaultPlugin();
        OrderStatusResponse response = plugin.getOrderStatus(new OrderStatusRequest(orderId));
        
        if (response.getStatus() == null) {
            log.warn("Order not found: {}", orderId);
            return ResponseEntity.notFound().build();
        }
        
        return ResponseEntity.ok(Map.of(
            "order_id", orderId,
            "status", response.getStatus(),
            "timestamp", response.getTimestamp()
        ));
    }

    /**
     * Create a new shopping cart.
     */
    @PostMapping("/carts")
    public ResponseEntity<Map<String, Object>> createCart(@RequestParam(value = "customer_id") String customerId) {
        log.info("Creating cart for customer: {}", customerId);
        
        try {
            CartPlugin plugin = cartPluginManager.getDefaultPlugin();
            Cart cart = plugin.createCart(customerId);
            
            return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "cart_id", cart.getId(),
                "customer_id", cart.getCustomerId(),
                "items_count", cart.getItems().size(),
                "total", cart.getTotal()
            ));
        } catch (Exception e) {
            log.error("Failed to create cart: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
                "error", "Failed to create cart"
            ));
        }
    }

    /**
     * Get cart by ID.
     */
    @GetMapping("/carts/{cartId}")
    public ResponseEntity<Map<String, Object>> getCart(@PathVariable String cartId) {
        log.info("Fetching cart: {}", cartId);
        
        CartPlugin plugin = cartPluginManager.getDefaultPlugin();
        Cart cart = plugin.getCart(cartId);
        
        if (cart == null) {
            log.warn("Cart not found: {}", cartId);
            return ResponseEntity.notFound().build();
        }
        
        return ResponseEntity.ok(Map.of(
            "cart_id", cart.getId(),
            "customer_id", cart.getCustomerId(),
            "items", cart.getItems(),
            "total", cart.getTotal()
        ));
    }

    /**
     * Health check endpoint for execution-layer commerce service.
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        OrderPlugin orderPlugin = orderPluginManager.getDefaultPlugin();
        CartPlugin cartPlugin = cartPluginManager.getDefaultPlugin();
        
        return ResponseEntity.ok(Map.of(
            "status", "UP",
            "service", "execution-layer-commerce",
            "order_plugin", orderPlugin.getClass().getSimpleName(),
            "cart_plugin", cartPlugin.getClass().getSimpleName()
        ));
    }
}
