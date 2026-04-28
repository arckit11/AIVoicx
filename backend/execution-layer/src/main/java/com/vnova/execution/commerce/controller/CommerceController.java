package com.vnova.execution.commerce.controller;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.vnova.execution.commerce.exception.UnsupportedActionException;
import com.vnova.execution.commerce.model.Cart;
import com.vnova.execution.commerce.model.OrderCreateRequest;
import com.vnova.execution.commerce.model.OrderCreateResponse;
import com.vnova.execution.commerce.model.OrderStatusRequest;
import com.vnova.execution.commerce.model.OrderStatusResponse;
import com.vnova.execution.commerce.plugin.CartPlugin;
import com.vnova.execution.commerce.plugin.CartPluginManager;
import com.vnova.execution.commerce.plugin.OrderPlugin;
import com.vnova.execution.commerce.plugin.OrderPluginManager;
import com.vnova.execution.plugin.dispatcher.ActionDispatcher;
import com.vnova.execution.plugin.formatter.ExecutionResponseFormatter;
import com.vnova.execution.plugin.model.ActionExecutionRequest;
import com.vnova.execution.plugin.model.ExecutionErrorCode;
import com.vnova.execution.plugin.model.ExecutionResponse;
import com.vnova.execution.plugin.validation.ActionRequestValidator;

import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Mono;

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
@RequestMapping("/api/execution/commerce")
public class CommerceController {

    private final OrderPluginManager orderPluginManager;
    private final CartPluginManager cartPluginManager;
    private final ActionDispatcher actionDispatcher;
    private final ExecutionResponseFormatter formatter;

    public CommerceController(OrderPluginManager orderPluginManager,
                              CartPluginManager cartPluginManager,
                              ActionDispatcher actionDispatcher,
                              ExecutionResponseFormatter formatter) {
        this.orderPluginManager = orderPluginManager;
        this.cartPluginManager = cartPluginManager;
        this.actionDispatcher = actionDispatcher;
        this.formatter = formatter;
    }

    /**
     * Execute an action from the Core Platform.
     * 
     * Receives an ActionExecutionRequest, validates it, and dispatches to the appropriate handler.
     * 
     * VALIDATION LAYERS:
     * 1. Jackson deserialization - Converts JSON, validates @NotNull annotations
     * 2. ActionTypeDeserializer - Converts action string to enum, fails if invalid
     * 3. ActionRequestValidator - Validates action-payload contract
     * 
    * CONTRACT:
    * - Input: Valid ActionExecutionRequest with valid ActionType
    * - Output: ExecutionResponse with success status and metadata
     * - On error: Returns 400 Bad Request with error message
     * 
     * Supported actions:
     * - SEARCH_PRODUCTS: Search product catalog
     * - ADD_TO_CART: Add item to shopping cart
     * - REMOVE_FROM_CART: Remove item from shopping cart
     * - CHECKOUT: Begin/complete checkout process
     * 
     * @param request The action execution request
     * @return Response with action result
     */
    @PostMapping("/execute-action")
    public ResponseEntity<ExecutionResponse> executeAction(@Valid @RequestBody ActionExecutionRequest request) {
        log.info("Executing action: {} with session: {}", request.getAction(), request.getSessionId());
        
        try {
            // Validate the entire request (action-payload contract)
            ActionRequestValidator.validate(request);
            
            // Dispatch the action
            ExecutionResponse response = actionDispatcher.dispatch(request);
            
            return ResponseEntity.ok(response);
        } catch (UnsupportedActionException e) {
            log.warn("Unsupported action request: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(
                formatter.error(ExecutionErrorCode.UNSUPPORTED_ACTION, e.getMessage(), request.getSessionId())
            );
        } catch (IllegalArgumentException e) {
            log.warn("Invalid action request: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(
                formatter.error(ExecutionErrorCode.INVALID_PAYLOAD, e.getMessage(), request.getSessionId())
            );
        } catch (Exception e) {
            log.error("Error executing action: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(
                formatter.error(ExecutionErrorCode.INTERNAL_ERROR, "Failed to execute action", request.getSessionId())
            );
        }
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
    public Mono<ResponseEntity<Map<String, Object>>> createOrder(@RequestBody OrderCreateRequest request) {
        log.info("Creating order");
        
        try {
            OrderPlugin plugin = orderPluginManager.getDefaultPlugin();
            return plugin.createOrder(request)
                .map(response -> ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                    "order_id", response.getOrderId(),
                    "checkout_session_id", response.getCheckoutSessionId(),
                    "status", response.getStatus(),
                    "created_at", response.getCreatedAt(),
                    "message", response.getMessage()
                )))
                .onErrorResume(IllegalArgumentException.class, e -> {
                    log.warn("Invalid order request: {}", e.getMessage());
                    return Mono.just(ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of(
                        "error", e.getMessage()
                    )));
                });
        } catch (IllegalArgumentException e) {
            log.warn("Invalid order request: {}", e.getMessage());
            return Mono.just(ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of(
                "error", e.getMessage()
            )));
        }
    }

    /**
     * Get order status.
     */
    @GetMapping("/orders/{orderId}/status")
    public Mono<ResponseEntity<Map<String, Object>>> getOrderStatus(@PathVariable String orderId) {
        log.info("Querying status for order: {}", orderId);
        
        OrderPlugin plugin = orderPluginManager.getDefaultPlugin();
        return plugin.getOrderStatus(new OrderStatusRequest(orderId))
            .map(response -> {
                if (response.getStatus() == null) {
                    log.warn("Order not found: {}", orderId);
                    return ResponseEntity.<Map<String, Object>>notFound().build();
                }

                return ResponseEntity.ok(Map.of(
                    "order_id", orderId,
                    "status", response.getStatus(),
                    "timestamp", response.getTimestamp()
                ));
            });
    }

    /**
     * Create a new shopping cart.
     */
    @PostMapping("/carts")
    public Mono<ResponseEntity<Map<String, Object>>> createCart(@RequestParam(value = "customer_id") String customerId) {
        log.info("Creating cart for customer: {}", customerId);
        
        try {
            CartPlugin plugin = cartPluginManager.getDefaultPlugin();
            return plugin.createCart(customerId)
                .map(cart -> ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                    "cart_id", cart.getId(),
                    "customer_id", cart.getCustomerId(),
                    "items_count", cart.getItems().size(),
                    "total", cart.getTotal()
                )));
        } catch (Exception e) {
            log.error("Failed to create cart: {}", e.getMessage());
            return Mono.just(ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
                "error", "Failed to create cart"
            )));
        }
    }

    /**
     * Get cart by ID.
     */
    @GetMapping("/carts/{cartId}")
    public Mono<ResponseEntity<Map<String, Object>>> getCart(@PathVariable String cartId) {
        log.info("Fetching cart: {}", cartId);
        
        CartPlugin plugin = cartPluginManager.getDefaultPlugin();
        return plugin.getCart(cartId)
            .map(cart -> ResponseEntity.ok(Map.of(
                "cart_id", cart.getId(),
                "customer_id", cart.getCustomerId(),
                "items", cart.getItems(),
                "total", cart.getTotal()
            )))
            .defaultIfEmpty(ResponseEntity.notFound().build());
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
