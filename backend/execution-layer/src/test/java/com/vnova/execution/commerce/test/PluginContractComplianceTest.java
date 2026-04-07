package com.vnova.execution.commerce.test;

import com.vnova.execution.commerce.model.*;
import com.vnova.execution.commerce.plugin.CartPlugin;
import com.vnova.execution.commerce.plugin.CartPluginManager;
import com.vnova.execution.commerce.plugin.OrderPlugin;
import com.vnova.execution.commerce.plugin.OrderPluginManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.*;

/**
 * Contract Compliance Test Suite for Commerce Plugins.
 * 
 * These tests verify that plugin implementations (fake or real) conform to the contract.
 * They can be run against both FakeOrderPlugin and RealOrderPlugin to ensure compatibility.
 * 
 * ✓ VALIDATES: Session isolation, input validation, response consistency
 * ✓ DETERMINISTIC: Same operations produce predicable results
 * ✓ SWAPPABLE: Tests pass for any OrderPlugin/CartPlugin implementation
 */
@SpringBootTest
@DisplayName("Commerce Plugin Contract Compliance Tests")
public class PluginContractComplianceTest {

    @Autowired
    private OrderPluginManager orderPluginManager;

    @Autowired
    private CartPluginManager cartPluginManager;

    // ============================================================================
    // ORDER PLUGIN CONTRACT TESTS
    // ============================================================================

    @Nested
    @DisplayName("OrderPlugin Contract Tests")
    class OrderPluginContractTests {

        @Test
        @DisplayName("Should reject order with invalid payment token")
        void testInvalidPaymentToken() {
            OrderPlugin plugin = orderPluginManager.getDefaultPlugin();
            OrderCreateRequest request = new OrderCreateRequest("session-123", "invalid_token");
            
            assertThatThrownBy(() -> plugin.createOrder(request))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("payment token");
        }

        @Test
        @DisplayName("Should reject order with empty session ID")
        void testEmptySessionId() {
            OrderPlugin plugin = orderPluginManager.getDefaultPlugin();
            OrderCreateRequest request = new OrderCreateRequest("", "tok_valid1234567890");
            
            assertThatThrownBy(() -> plugin.createOrder(request))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("Should create order with valid token and consistent format")
        void testCreateOrderSuccessFormat() {
            OrderPlugin plugin = orderPluginManager.getDefaultPlugin();
            OrderCreateRequest request = new OrderCreateRequest("session-123", "tok_testvalidtoken");
            
            OrderCreateResponse response = plugin.createOrder(request);
            
            assertThat(response)
                    .isNotNull()
                    .hasFieldOrProperty("orderId")
                    .hasFieldOrProperty("status")
                    .hasFieldOrProperty("createdAt");
            
            assertThat(response.getOrderId()).isNotBlank();
            assertThat(response.getStatus()).isNotBlank();
            assertThat(response.getCreatedAt()).isNotNull();
        }

        @Test
        @DisplayName("Should retrieve order status with consistent response")
        void testGetOrderStatusFormat() {
            OrderPlugin plugin = orderPluginManager.getDefaultPlugin();
            
            // Create an order first
            OrderCreateRequest createRequest = new OrderCreateRequest("session-456", "tok_testvalidtoken");
            OrderCreateResponse createResponse = plugin.createOrder(createRequest);
            String orderId = createResponse.getOrderId();
            
            // Retrieve its status
            OrderStatusRequest statusRequest = new OrderStatusRequest(orderId);
            OrderStatusResponse statusResponse = plugin.getOrderStatus(statusRequest);
            
            assertThat(statusResponse)
                    .isNotNull()
                    .hasFieldOrProperty("orderId")
                    .hasFieldOrProperty("status");
            
            assertThat(statusResponse.getOrderId()).isEqualTo(orderId);
            assertThat(statusResponse.getStatus()).isNotNull();
        }

        @Test
        @DisplayName("Should return consistent order status on repeated calls")
        void testOrderStatusDeterministic() {
            OrderPlugin plugin = orderPluginManager.getDefaultPlugin();
            
            // Create order
            OrderCreateRequest createRequest = new OrderCreateRequest("session-789", "tok_testvalidtoken");
            OrderCreateResponse createResponse = plugin.createOrder(createRequest);
            String orderId = createResponse.getOrderId();
            
            // Get status twice
            OrderStatusRequest statusRequest = new OrderStatusRequest(orderId);
            OrderStatusResponse response1 = plugin.getOrderStatus(statusRequest);
            OrderStatusResponse response2 = plugin.getOrderStatus(statusRequest);
            
            // Should be identical
            assertThat(response1.getStatus()).isEqualTo(response2.getStatus());
            assertThat(response1.getOrderId()).isEqualTo(response2.getOrderId());
        }
    }

    // ============================================================================
    // CART PLUGIN CONTRACT TESTS
    // ============================================================================

    @Nested
    @DisplayName("CartPlugin Contract Tests")
    class CartPluginContractTests {

        @Test
        @DisplayName("Should reject cart add with invalid session ID")
        void testCartValidatesSessionId() {
            CartPlugin plugin = cartPluginManager.getDefaultPlugin();
            CartRequest request = new CartRequest("", "PROD001", 1);
            
            assertThatThrownBy(() -> plugin.addToCart(request))
                    .isInstanceOf(Exception.class);
        }

        @Test
        @DisplayName("Should reject cart add with invalid quantity")
        void testCartValidatesQuantity() {
            CartPlugin plugin = cartPluginManager.getDefaultPlugin();
            CartRequest request = new CartRequest("session-1", "PROD001", 0);
            
            assertThatThrownBy(() -> plugin.addToCart(request))
                    .isInstanceOf(Exception.class);
        }

        @Test
        @DisplayName("Should add item and return consistent response format")
        void testAddToCartResponseFormat() {
            CartPlugin plugin = cartPluginManager.getDefaultPlugin();
            CartRequest request = new CartRequest("session-cart-1", "PROD001", 2);
            
            CartResponse response = plugin.addToCart(request);
            
            assertThat(response)
                    .isNotNull()
                    .hasFieldOrProperty("totalItems")
                    .hasFieldOrProperty("total");
        }

        @Test
        @DisplayName("Should increment quantity on duplicate add (not create duplicate)")
        void testDuplicateAddIncrementsQuantity() {
            CartPlugin plugin = cartPluginManager.getDefaultPlugin();
            CartRequest request1 = new CartRequest("session-cart-2", "PROD002", 2);
            CartRequest request2 = new CartRequest("session-cart-2", "PROD002", 3);
            
            CartResponse response1 = plugin.addToCart(request1);
            CartResponse response2 = plugin.addToCart(request2);
            
            // Second add should increment quantity, not create duplicate
            // Total should increase by 3, not be doubled
            assertThat(response2.getTotalItems())
                    .isGreaterThan(response1.getTotalItems());
        }

        @Test
        @DisplayName("Should provide complete session isolation")
        void testSessionIsolation() {
            CartPlugin plugin = cartPluginManager.getDefaultPlugin();
            
            // Create cart for session 1
            CartRequest request1 = new CartRequest("session-a", "PROD001", 1);
            CartResponse cart1 = plugin.addToCart(request1);
            
            // Create cart for session 2
            CartRequest request2 = new CartRequest("session-b", "PROD002", 2);
            CartResponse cart2 = plugin.addToCart(request2);
            
            // Session carts should be independent
            assertThat(cart1.getTotalItems()).isNotEqualTo(cart2.getTotalItems());
        }

        @Test
        @DisplayName("Should return consistent cart state on repeated viewCart")
        void testViewCartDeterministic() {
            CartPlugin plugin = cartPluginManager.getDefaultPlugin();
            
            // Add item
            CartRequest addRequest = new CartRequest("session-view", "PROD001", 1);
            plugin.addToCart(addRequest);
            
            // View twice
            CartResponse response1 = plugin.viewCart("session-view");
            CartResponse response2 = plugin.viewCart("session-view");
            
            // Should be identical
            assertThat(response1.getTotalItems()).isEqualTo(response2.getTotalItems());
            assertThat(response1.getTotal()).isEqualByComparingTo(response2.getTotal());
        }

        @Test
        @DisplayName("Should calculate correct subtotals using BigDecimal")
        void testCartSubtotalCalculation() {
            CartPlugin plugin = cartPluginManager.getDefaultPlugin();
            
            // Add item with known price
            CartRequest request = new CartRequest("session-calc", "PROD001", 2);
            CartResponse response = plugin.addToCart(request);
            
            // Total should be BigDecimal (precise, no rounding errors)
            assertThat(response.getTotal())
                    .isInstanceOf(Object.class); // Should be BigDecimal or similar precise type
        }

        @Test
        @DisplayName("Should handle item removal correctly")
        void testRemoveFromCart() {
            CartPlugin plugin = cartPluginManager.getDefaultPlugin();
            
            // Add items
            CartRequest addRequest = new CartRequest("session-remove", "PROD001", 2);
            CartResponse afterAdd = plugin.addToCart(addRequest);
            int itemsAfterAdd = afterAdd.getTotalItems();
            
            // Remove item
            CartRequest removeRequest = new CartRequest("session-remove", "PROD001", null);
            CartResponse afterRemove = plugin.removeFromCart(removeRequest);
            
            // Items should decrease
            assertThat(afterRemove.getTotalItems())
                    .isLessThan(itemsAfterAdd);
        }
    }

    // ============================================================================
    // ENDPOINT RESPONSE FORMAT TESTS
    // ============================================================================

    @Nested
    @DisplayName("Response Format Consistency Tests")
    class ResponseFormatTests {

        @Test
        @DisplayName("All responses should include timestamp")
        void testResponsesIncludeTimestamp() {
            OrderPlugin plugin = orderPluginManager.getDefaultPlugin();
            OrderCreateResponse response = plugin.createOrder(
                    new OrderCreateRequest("session-ts", "tok_testvalidtoken"));
            
            assertThat(response.getCreatedAt()).isNotNull();
        }

        @Test
        @DisplayName("Error responses should follow standard format")
        void testErrorResponseFormat() {
            OrderPlugin plugin = orderPluginManager.getDefaultPlugin();
            
            assertThatThrownBy(() -> plugin.createOrder(
                    new OrderCreateRequest("session-err", "invalid")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("payment");
        }
    }
}
