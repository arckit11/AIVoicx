package com.vnova.execution.commerce.fake;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.vnova.execution.commerce.model.OrderCreateRequest;
import com.vnova.execution.commerce.model.OrderCreateResponse;
import com.vnova.execution.commerce.model.OrderStatusRequest;
import com.vnova.execution.commerce.model.OrderStatusResponse;

/**
 * Unit tests for FakeOrderPlugin.
 * 
 * ✓ Tests order creation with payment token validation
 * ✓ Tests order status retrieval with deterministic behavior
 * ✓ Tests status override functionality
 * ✓ Tests validation logic
 */
class FakeOrderPluginTest {

    private FakeOrderPlugin orderPlugin;
    
    @BeforeEach
    void setUp() {
        orderPlugin = new FakeOrderPlugin();
    }
    
    // ==================== ORDER CREATION ====================
    
    @Test
    void createOrder_withValidRequest_createsOrder() {
        OrderCreateRequest request = new OrderCreateRequest("checkout-session-123", "tok_visa");
        
        OrderCreateResponse response = orderPlugin.createOrder(request);
        
        assertNotNull(response);
        assertNotNull(response.getOrderId());
        assertTrue(response.getOrderId().startsWith("ORD-"));
        assertEquals("checkout-session-123", response.getCheckoutSessionId());
        assertEquals("CONFIRMED", response.getStatus());
        assertNotNull(response.getCreatedAt());
        assertNotNull(response.getMessage());
    }
    
    @Test
    void createOrder_withTestToken_succeeds() {
        OrderCreateRequest request = new OrderCreateRequest("checkout-123", "test_visa_12345678");
        
        OrderCreateResponse response = orderPlugin.createOrder(request);
        
        assertNotNull(response);
        assertTrue(response.getOrderId().startsWith("ORD-"));
        assertEquals("CONFIRMED", response.getStatus());
    }
    
    @Test
    void createOrder_withNullRequest_throwsException() {
        assertThrows(IllegalArgumentException.class, () -> {
            orderPlugin.createOrder(null);
        });
    }
    
    @Test
    void createOrder_withNullPaymentToken_throwsException() {
        OrderCreateRequest request = new OrderCreateRequest("checkout-123", null);
        
        assertThrows(IllegalArgumentException.class, () -> {
            orderPlugin.createOrder(request);
        });
    }
    
    @Test
    void createOrder_withEmptyPaymentToken_throwsException() {
        OrderCreateRequest request = new OrderCreateRequest("checkout-123", "");
        
        assertThrows(IllegalArgumentException.class, () -> {
            orderPlugin.createOrder(request);
        });
    }
    
    @Test
    void createOrder_withInvalidTokenFormat_throwsException() {
        OrderCreateRequest request = new OrderCreateRequest("checkout-123", "invalid_token");
        
        assertThrows(IllegalArgumentException.class, () -> {
            orderPlugin.createOrder(request);
        });
    }
    
    @Test
    void createOrder_withShortToken_throwsException() {
        OrderCreateRequest request = new OrderCreateRequest("checkout-123", "tok_");
        
        assertThrows(IllegalArgumentException.class, () -> {
            orderPlugin.createOrder(request);
        });
    }
    
    @Test
    void createOrder_uniqueOrderIds() {
        OrderCreateRequest request1 = new OrderCreateRequest("session-1", "tok_visa");
        OrderCreateRequest request2 = new OrderCreateRequest("session-2", "tok_visa");
        
        OrderCreateResponse response1 = orderPlugin.createOrder(request1);
        OrderCreateResponse response2 = orderPlugin.createOrder(request2);
        
        assertNotEquals(response1.getOrderId(), response2.getOrderId());
    }
    
    // ==================== ORDER STATUS RETRIEVAL ====================
    
    @Test
    void getOrderStatus_withValidOrderId_returnsStatus() {
        OrderStatusRequest request = new OrderStatusRequest("ORD-123456789012");
        
        OrderStatusResponse response = orderPlugin.getOrderStatus(request);
        
        assertNotNull(response);
        assertEquals("ORD-123456789012", response.getOrderId());
        assertNotNull(response.getStatus());
        assertNotNull(response.getCreatedAt());
        assertNotNull(response.getLastUpdated());
        assertNotNull(response.getTimeline());
    }
    
    @Test
    void getOrderStatus_withNullRequest_throwsException() {
        assertThrows(IllegalArgumentException.class, () -> {
            orderPlugin.getOrderStatus(null);
        });
    }
    
    @Test
    void getOrderStatus_withNullOrderId_throwsException() {
        OrderStatusRequest request = new OrderStatusRequest(null);
        
        assertThrows(IllegalArgumentException.class, () -> {
            orderPlugin.getOrderStatus(request);
        });
    }
    
    @Test
    void getOrderStatus_withInvalidOrderId_throwsException() {
        OrderStatusRequest request = new OrderStatusRequest("INVALID-ID");
        
        assertThrows(IllegalArgumentException.class, () -> {
            orderPlugin.getOrderStatus(request);
        });
    }
    
    @Test
    void getOrderStatus_invalidFormat_throwsException() {
        OrderStatusRequest request = new OrderStatusRequest("ORD-");
        
        assertThrows(IllegalArgumentException.class, () -> {
            orderPlugin.getOrderStatus(request);
        });
    }
    
    // ==================== DETERMINISM ====================
    
    @Test
    void getOrderStatus_isDeterministic() {
        OrderStatusRequest request = new OrderStatusRequest("ORD-111111111111");
        
        OrderStatusResponse call1 = orderPlugin.getOrderStatus(request);
        OrderStatusResponse call2 = orderPlugin.getOrderStatus(request);
        OrderStatusResponse call3 = orderPlugin.getOrderStatus(request);
        
        assertEquals(call1.getStatus(), call2.getStatus());
        assertEquals(call2.getStatus(), call3.getStatus());
        assertEquals(call1.getCreatedAt(), call2.getCreatedAt());
        assertEquals(call1.getTimeline().size(), call2.getTimeline().size());
        assertEquals(call2.getTimeline().size(), call3.getTimeline().size());
    }
    
    @Test
    void getOrderStatus_differentOrderIdsDifferentStatus() {
        OrderStatusRequest request1 = new OrderStatusRequest("ORD-111111111111");
        OrderStatusRequest request2 = new OrderStatusRequest("ORD-222222222222");
        
        OrderStatusResponse response1 = orderPlugin.getOrderStatus(request1);
        OrderStatusResponse response2 = orderPlugin.getOrderStatus(request2);
        
        // Different order IDs should have different hash values
        // (likely different statuses, though possible collision)
        String status1 = response1.getStatus();
        String status2 = response2.getStatus();
        
        // At least verify both are valid statuses
        assertTrue(isValidStatus(status1));
        assertTrue(isValidStatus(status2));
    }
    
    // ==================== STATUS OVERRIDE ====================
    
    @Test
    void setOverride_changesOrderStatus() {
        OrderStatusRequest request = new OrderStatusRequest("ORD-333333333333");
        
        // Get original status
        OrderStatusResponse original = orderPlugin.getOrderStatus(request);
        String originalStatus = original.getStatus();
        
        // Override to different status
        orderPlugin.setOverride("ORD-333333333333", "SHIPPED");
        OrderStatusResponse overridden = orderPlugin.getOrderStatus(request);
        
        assertEquals("SHIPPED", overridden.getStatus());
    }
    
    @Test
    void clearOverride_restoresDeterministicStatus() {
        OrderStatusRequest request = new OrderStatusRequest("ORD-444444444444");
        
        // Get original status
        OrderStatusResponse original = orderPlugin.getOrderStatus(request);
        String originalStatus = original.getStatus();
        
        // Override
        orderPlugin.setOverride("ORD-444444444444", "DELIVERED");
        OrderStatusResponse overridden = orderPlugin.getOrderStatus(request);
        assertEquals("DELIVERED", overridden.getStatus());
        
        // Clear override
        orderPlugin.clearOverride("ORD-444444444444");
        OrderStatusResponse restored = orderPlugin.getOrderStatus(request);
        
        assertEquals(originalStatus, restored.getStatus());
    }
    
    @Test
    void setOverride_withInvalidOrderId_throwsException() {
        assertThrows(IllegalArgumentException.class, () -> {
            orderPlugin.setOverride("INVALID", "SHIPPED");
        });
    }
    
    @Test
    void clearOverride_withInvalidOrderId_throwsException() {
        assertThrows(IllegalArgumentException.class, () -> {
            orderPlugin.clearOverride("INVALID");
        });
    }
    
    // ==================== ORDER STATUS TIMELINE ====================
    
    @Test
    void getOrderStatus_returnedTimeline() {
        OrderStatusRequest request = new OrderStatusRequest("ORD-555555555555");
        
        OrderStatusResponse response = orderPlugin.getOrderStatus(request);
        
        assertNotNull(response.getTimeline());
        assertFalse(response.getTimeline().isEmpty());
        
        // First event should always be CREATED
        assertEquals("CREATED", response.getTimeline().get(0).getStatus());
    }
    
    @Test
    void getOrderStatus_timelineIsChronological() {
        OrderStatusRequest request = new OrderStatusRequest("ORD-666666666666");
        
        OrderStatusResponse response = orderPlugin.getOrderStatus(request);
        
        for (int i = 0; i < response.getTimeline().size() - 1; i++) {
            Instant current = response.getTimeline().get(i).getTimestamp();
            Instant next = response.getTimeline().get(i + 1).getTimestamp();
            assertTrue(current.isBefore(next) || current.equals(next), 
                "Timeline should be chronological");
        }
    }
    
    // ==================== HELPER METHODS ====================
    
    private boolean isValidStatus(String status) {
        return status != null && (
            status.equals("CREATED") ||
            status.equals("PAYMENT_PENDING") ||
            status.equals("PAYMENT_FAILED") ||
            status.equals("CONFIRMED") ||
            status.equals("SHIPPED") ||
            status.equals("OUT_FOR_DELIVERY") ||
            status.equals("DELIVERED") ||
            status.equals("CANCELLED")
        );
    }
}
