package com.vnova.execution.plugin.adapter;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.vnova.execution.commerce.model.CartResponse;
import com.vnova.execution.commerce.model.OrderCreateResponse;
import com.vnova.execution.commerce.model.OrderCreateRequest;
import com.vnova.execution.commerce.plugin.CartPlugin;
import com.vnova.execution.commerce.plugin.CartPluginManager;
import com.vnova.execution.commerce.plugin.OrderPlugin;
import com.vnova.execution.commerce.plugin.OrderPluginManager;
import com.vnova.execution.plugin.formatter.ExecutionResponseFormatter;
import com.vnova.execution.plugin.formatter.ExecutionResponseFormatterImpl;
import com.vnova.execution.plugin.model.ExecutionResponse;

import reactor.core.publisher.Mono;

class FakeCommerceAdapterImplTest {

    private CartPluginManager cartPluginManager;
    private OrderPluginManager orderPluginManager;
    private CartPlugin cartPlugin;
    private OrderPlugin orderPlugin;
    private ExecutionResponseFormatter formatter;
    private FakeCommerceAdapterImpl adapter;

    @BeforeEach
    void setUp() {
        cartPlugin = mock(CartPlugin.class);
        orderPlugin = mock(OrderPlugin.class);
        cartPluginManager = mock(CartPluginManager.class);
        orderPluginManager = mock(OrderPluginManager.class);
        formatter = new ExecutionResponseFormatterImpl();

        when(cartPluginManager.getDefaultPlugin()).thenReturn(cartPlugin);
        when(orderPluginManager.getDefaultPlugin()).thenReturn(orderPlugin);

        adapter = new FakeCommerceAdapterImpl(formatter, cartPluginManager, orderPluginManager);
    }

    @Test
    void addToCart_withValidProduct_updatesBackendCartState() {
        CartResponse cartResponse = new CartResponse();
        cartResponse.setSessionId("session-123");
        cartResponse.setTotalItems(2);
        cartResponse.setTotal(BigDecimal.valueOf(50.00));
        cartResponse.setItems(List.of(Map.of("sku_id", "SKU-1", "quantity", 2, "line_total", BigDecimal.valueOf(50.00))));
        cartResponse.setMessage("Item added to cart");

        when(cartPlugin.addToCart(any())).thenReturn(Mono.just(cartResponse));

        ExecutionResponse response = adapter.addToCart(Map.of("productId", "SKU-1", "quantity", 2), "session-123");

        assertNotNull(response);
        assertTrue(response.isSuccess());

        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) response.getData();
        assertEquals("SUCCESS", data.get("status"));
        assertEquals("session-123", data.get("session_id"));

        @SuppressWarnings("unchecked")
        Map<String, Object> cart = (Map<String, Object>) data.get("cart");
        assertEquals(BigDecimal.valueOf(50.00), cart.get("total"));
        assertEquals(2, cart.get("total_items"));
    }

    @Test
    void removeFromCart_withValidProduct_updatesBackendCartState() {
        CartResponse cartResponse = new CartResponse();
        cartResponse.setSessionId("session-123");
        cartResponse.setTotalItems(0);
        cartResponse.setTotal(BigDecimal.ZERO);
        cartResponse.setItems(List.of());
        cartResponse.setMessage("Item removed from cart");

        when(cartPlugin.removeFromCart(any())).thenReturn(Mono.just(cartResponse));

        ExecutionResponse response = adapter.removeFromCart(Map.of("productId", "SKU-1"), "session-123");

        assertNotNull(response);
        assertTrue(response.isSuccess());

        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) response.getData();
        assertEquals("SUCCESS", data.get("status"));
        assertEquals("session-123", data.get("session_id"));

        @SuppressWarnings("unchecked")
        Map<String, Object> cart = (Map<String, Object>) data.get("cart");
        assertEquals(BigDecimal.ZERO, cart.get("total"));
        assertEquals(0, cart.get("total_items"));
    }

    @Test
    void checkout_withValidCartAndPaymentToken_returnsOrderAndCartSummary() {
        CartResponse cartResponse = new CartResponse();
        cartResponse.setSessionId("session-123");
        cartResponse.setTotalItems(1);
        cartResponse.setTotal(BigDecimal.valueOf(25.00));
        cartResponse.setItems(List.of(Map.of("sku_id", "SKU-1", "quantity", 1, "line_total", BigDecimal.valueOf(25.00))));

        OrderCreateResponse orderResponse = new OrderCreateResponse(
                "ORD-000000000001",
                "session-123",
                "CONFIRMED",
                java.time.Instant.now(),
                "Order successfully created"
        );

        when(cartPlugin.viewCart("session-123")).thenReturn(Mono.just(cartResponse));
        when(orderPlugin.createOrder(any(OrderCreateRequest.class))).thenReturn(Mono.just(orderResponse));

        ExecutionResponse response = adapter.checkout(Map.of("paymentToken", "tok_visa1234"), "session-123");

        assertNotNull(response);
        assertTrue(response.isSuccess());
        assertNotNull(response.getData());

        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) response.getData();
        assertEquals("SUCCESS", data.get("status"));
        assertEquals("Checkout completed successfully", data.get("message"));
        assertEquals("session-123", data.get("session_id"));
        assertTrue(data.containsKey("order"));
        assertTrue(data.containsKey("cart"));

        @SuppressWarnings("unchecked")
        Map<String, Object> order = (Map<String, Object>) data.get("order");
        assertEquals("ORD-000000000001", order.get("order_id"));
        assertEquals("CONFIRMED", order.get("status"));

        @SuppressWarnings("unchecked")
        Map<String, Object> cart = (Map<String, Object>) data.get("cart");
        assertEquals(BigDecimal.valueOf(25.00), cart.get("total"));
        assertEquals(1, cart.get("total_items"));
    }

    @Test
    void checkout_withEmptyCart_returnsInvalidPayloadError() {
        CartResponse cartResponse = new CartResponse();
        cartResponse.setSessionId("session-empty");
        cartResponse.setTotalItems(0);
        cartResponse.setTotal(BigDecimal.ZERO);
        cartResponse.setItems(List.of());

        when(cartPlugin.viewCart("session-empty")).thenReturn(Mono.just(cartResponse));

        ExecutionResponse response = adapter.checkout(Map.of("paymentToken", "tok_visa1234"), "session-empty");

        assertNotNull(response);
        assertFalse(response.isSuccess());
        assertEquals("INVALID_PAYLOAD", response.getError());
        assertEquals("Cannot checkout an empty cart", response.getMessage());
    }

    @Test
    void checkout_withoutPaymentToken_returnsInvalidPayloadError() {
        ExecutionResponse response = adapter.checkout(Map.of(), "session-123");

        assertNotNull(response);
        assertFalse(response.isSuccess());
        assertEquals("INVALID_PAYLOAD", response.getError());
        assertEquals("Field 'paymentToken' is required for CHECKOUT action", response.getMessage());
    }
}
