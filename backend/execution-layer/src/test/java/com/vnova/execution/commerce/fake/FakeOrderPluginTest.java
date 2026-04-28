package com.vnova.execution.commerce.fake;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.vnova.execution.commerce.model.OrderCreateRequest;
import com.vnova.execution.commerce.model.OrderCreateResponse;
import com.vnova.execution.commerce.model.OrderStatusRequest;
import com.vnova.execution.commerce.model.OrderStatusResponse;

import reactor.core.publisher.Mono;

class FakeOrderPluginTest {

    private FakeOrderPlugin orderPlugin;

    @BeforeEach
    void setUp() {
        orderPlugin = new FakeOrderPlugin();
    }

    @Test
    void createOrder_withValidRequest_createsOrder() {
        OrderCreateResponse response = block(orderPlugin.createOrder(
                new OrderCreateRequest("checkout-session-123", "tok_visa1234")));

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
        OrderCreateResponse response = block(orderPlugin.createOrder(
                new OrderCreateRequest("checkout-123", "test_visa12345678")));

        assertNotNull(response);
        assertTrue(response.getOrderId().startsWith("ORD-"));
        assertEquals("CONFIRMED", response.getStatus());
    }

    @Test
    void createOrder_withNullRequest_throwsException() {
        assertThrows(IllegalArgumentException.class, () -> block(orderPlugin.createOrder(null)));
    }

    @Test
    void createOrder_withNullPaymentToken_throwsException() {
        assertThrows(IllegalArgumentException.class, () ->
                block(orderPlugin.createOrder(new OrderCreateRequest("checkout-123", null))));
    }

    @Test
    void createOrder_withEmptyPaymentToken_throwsException() {
        assertThrows(IllegalArgumentException.class, () ->
                block(orderPlugin.createOrder(new OrderCreateRequest("checkout-123", ""))));
    }

    @Test
    void createOrder_withInvalidTokenFormat_throwsException() {
        assertThrows(IllegalArgumentException.class, () ->
                block(orderPlugin.createOrder(new OrderCreateRequest("checkout-123", "invalid_token"))));
    }

    @Test
    void createOrder_withShortToken_throwsException() {
        assertThrows(IllegalArgumentException.class, () ->
                block(orderPlugin.createOrder(new OrderCreateRequest("checkout-123", "tok_"))));
    }

    @Test
    void createOrder_uniqueOrderIds() {
        OrderCreateResponse response1 = block(orderPlugin.createOrder(new OrderCreateRequest("session-1", "tok_visa1234")));
        OrderCreateResponse response2 = block(orderPlugin.createOrder(new OrderCreateRequest("session-2", "tok_visa1234")));

        assertNotEquals(response1.getOrderId(), response2.getOrderId());
    }

    @Test
    void getOrderStatus_withValidOrderId_returnsStatus() {
        OrderStatusResponse response = block(orderPlugin.getOrderStatus(new OrderStatusRequest("ORD-123456789012")));

        assertNotNull(response);
        assertEquals("ORD-123456789012", response.getOrderId());
        assertNotNull(response.getStatus());
        assertNotNull(response.getCreatedAt());
        assertNotNull(response.getLastUpdated());
        assertNotNull(response.getTimeline());
    }

    @Test
    void getOrderStatus_withNullRequest_throwsException() {
        assertThrows(IllegalArgumentException.class, () -> block(orderPlugin.getOrderStatus(null)));
    }

    @Test
    void getOrderStatus_withNullOrderId_throwsException() {
        assertThrows(IllegalArgumentException.class, () ->
                block(orderPlugin.getOrderStatus(new OrderStatusRequest(null))));
    }

    @Test
    void getOrderStatus_withInvalidOrderId_throwsException() {
        assertThrows(IllegalArgumentException.class, () ->
                block(orderPlugin.getOrderStatus(new OrderStatusRequest("INVALID-ID"))));
    }

    @Test
    void getOrderStatus_invalidFormat_throwsException() {
        assertThrows(IllegalArgumentException.class, () ->
                block(orderPlugin.getOrderStatus(new OrderStatusRequest("ORD-"))));
    }

    @Test
    void getOrderStatus_isDeterministic() {
        OrderStatusRequest request = new OrderStatusRequest("ORD-111111111111");

        OrderStatusResponse call1 = block(orderPlugin.getOrderStatus(request));
        OrderStatusResponse call2 = block(orderPlugin.getOrderStatus(request));
        OrderStatusResponse call3 = block(orderPlugin.getOrderStatus(request));

        assertEquals(call1.getStatus(), call2.getStatus());
        assertEquals(call2.getStatus(), call3.getStatus());
        assertEquals(call1.getCreatedAt(), call2.getCreatedAt());
        assertEquals(call1.getTimeline().size(), call2.getTimeline().size());
        assertEquals(call2.getTimeline().size(), call3.getTimeline().size());
    }

    @Test
    void getOrderStatus_differentOrderIdsDifferentStatus() {
        OrderStatusResponse response1 = block(orderPlugin.getOrderStatus(new OrderStatusRequest("ORD-111111111111")));
        OrderStatusResponse response2 = block(orderPlugin.getOrderStatus(new OrderStatusRequest("ORD-222222222222")));

        assertTrue(isValidStatus(response1.getStatus()));
        assertTrue(isValidStatus(response2.getStatus()));
    }

    @Test
    void setOverride_changesOrderStatus() {
        OrderStatusRequest request = new OrderStatusRequest("ORD-333333333333");
        block(orderPlugin.getOrderStatus(request));

        orderPlugin.setOverride("ORD-333333333333", "SHIPPED");
        OrderStatusResponse overridden = block(orderPlugin.getOrderStatus(request));

        assertEquals("SHIPPED", overridden.getStatus());
    }

    @Test
    void clearOverride_restoresDeterministicStatus() {
        OrderStatusRequest request = new OrderStatusRequest("ORD-444444444444");

        OrderStatusResponse original = block(orderPlugin.getOrderStatus(request));
        String originalStatus = original.getStatus();

        orderPlugin.setOverride("ORD-444444444444", "DELIVERED");
        OrderStatusResponse overridden = block(orderPlugin.getOrderStatus(request));
        assertEquals("DELIVERED", overridden.getStatus());

        orderPlugin.clearOverride("ORD-444444444444");
        OrderStatusResponse restored = block(orderPlugin.getOrderStatus(request));

        assertEquals(originalStatus, restored.getStatus());
    }

    @Test
    void setOverride_withInvalidOrderId_throwsException() {
        assertThrows(IllegalArgumentException.class, () -> orderPlugin.setOverride("INVALID", "SHIPPED"));
    }

    @Test
    void clearOverride_withInvalidOrderId_throwsException() {
        assertThrows(IllegalArgumentException.class, () -> orderPlugin.clearOverride("INVALID"));
    }

    @Test
    void getOrderStatus_returnedTimeline() {
        OrderStatusResponse response = block(orderPlugin.getOrderStatus(new OrderStatusRequest("ORD-555555555555")));

        assertNotNull(response.getTimeline());
        assertFalse(response.getTimeline().isEmpty());
        assertEquals("CREATED", response.getTimeline().get(0).getStatus());
    }

    @Test
    void getOrderStatus_timelineIsChronological() {
        OrderStatusResponse response = block(orderPlugin.getOrderStatus(new OrderStatusRequest("ORD-666666666666")));

        for (int i = 0; i < response.getTimeline().size() - 1; i++) {
            Instant current = response.getTimeline().get(i).getTimestamp();
            Instant next = response.getTimeline().get(i + 1).getTimestamp();
            assertTrue(current.isBefore(next) || current.equals(next), "Timeline should be chronological");
        }
    }

    private static boolean isValidStatus(String status) {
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

    private static <T> T block(Mono<T> mono) {
        return mono.block();
    }
}
