package com.vnova.core.commerce.plugin;

import com.vnova.contracts.plugin.PluginAction;
import com.vnova.contracts.plugin.PluginCommand;
import com.vnova.contracts.plugin.PluginResponse;
import com.vnova.contracts.plugin.PluginResponseStatus;
import com.vnova.core.plugin.PluginResponseBuilder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class OrderCreatePluginHandlerTest {

    private OrderCreatePluginHandler handler;

    @BeforeEach
    void setUp() {
        handler = new OrderCreatePluginHandler(new PluginResponseBuilder());
    }

    @Test
    void supportedAction_shouldReturnOrderCreate() {
        assertEquals(PluginAction.ORDER_CREATE, handler.supportedAction());
    }

    @Test
    void execute_shouldCreateOrderFromPaymentToken() {
        PluginCommand command = new PluginCommand(
                PluginAction.ORDER_CREATE,
                Map.of("checkout_session_id", "cs_abc123", "payment_token", "tok_stripe_xyz"),
                "sess-001", "tenant-1", "corr-800", Instant.now()
        );

        PluginResponse response = handler.execute(command);

        assertEquals(PluginResponseStatus.SUCCESS, response.status());
        assertEquals(PluginAction.ORDER_CREATE, response.action());

        assertNotNull(response.data().get("order_id"));
        assertTrue(response.data().get("order_id").toString().startsWith("ORD-"));

        assertEquals("cs_abc123", response.data().get("checkout_session_id"));
        assertEquals("CONFIRMED", response.data().get("status"));
        assertNotNull(response.data().get("created_at"));
        assertNotNull(response.data().get("message"));
        assertTrue(response.data().get("message").toString().contains("has been placed successfully"));
    }

    @Test
    void execute_shouldPropagateCorrelationId() {
        PluginCommand command = new PluginCommand(
                PluginAction.ORDER_CREATE,
                Map.of("checkout_session_id", "cs_def456", "payment_token", "tok_razorpay_abc"),
                "sess-002", "tenant-1", "corr-900", Instant.now()
        );

        PluginResponse response = handler.execute(command);

        assertEquals("corr-900", response.correlationId());
        assertNotNull(response.timestamp());
    }

    @Test
    void execute_shouldHandleMissingPayloadGracefully() {
        PluginCommand command = new PluginCommand(
                PluginAction.ORDER_CREATE,
                Map.of(),
                "sess-003", "tenant-1", "corr-950", Instant.now()
        );

        PluginResponse response = handler.execute(command);

        assertEquals(PluginResponseStatus.SUCCESS, response.status());
        assertEquals("UNKNOWN", response.data().get("checkout_session_id"));
        assertNotNull(response.data().get("order_id"));
    }
}
