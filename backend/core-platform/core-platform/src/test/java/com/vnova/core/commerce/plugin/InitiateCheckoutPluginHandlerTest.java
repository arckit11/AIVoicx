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

class InitiateCheckoutPluginHandlerTest {

    private InitiateCheckoutPluginHandler handler;

    @BeforeEach
    void setUp() {
        handler = new InitiateCheckoutPluginHandler(new PluginResponseBuilder());
    }

    @Test
    void supportedAction_shouldReturnInitiateCheckout() {
        assertEquals(PluginAction.INITIATE_CHECKOUT, handler.supportedAction());
    }

    @Test
    void execute_shouldReturnCheckoutSessionWithUrl() {
        PluginCommand command = new PluginCommand(
                PluginAction.INITIATE_CHECKOUT,
                Map.of("session_id", "sess-001"),
                "sess-001", "tenant-1", "corr-500", Instant.now()
        );

        PluginResponse response = handler.execute(command);

        assertEquals(PluginResponseStatus.SUCCESS, response.status());
        assertEquals(PluginAction.INITIATE_CHECKOUT, response.action());

        assertNotNull(response.data().get("checkout_session_id"));
        assertTrue(response.data().get("checkout_session_id").toString().startsWith("cs_"));

        assertNotNull(response.data().get("checkout_url"));
        assertTrue(response.data().get("checkout_url").toString().startsWith("https://checkout.vnova.com/pay/"));

        assertNotNull(response.data().get("expires_at"));

        assertEquals("Your cart is ready. Please complete payment in the secure checkout screen.",
                response.data().get("message"));
    }

    @Test
    void execute_shouldPropagateCorrelationId() {
        PluginCommand command = new PluginCommand(
                PluginAction.INITIATE_CHECKOUT,
                Map.of("session_id", "sess-002"),
                "sess-002", "tenant-1", "corr-600", Instant.now()
        );

        PluginResponse response = handler.execute(command);

        assertEquals("corr-600", response.correlationId());
        assertNotNull(response.timestamp());
    }

    @Test
    void execute_shouldFallbackToCommandSessionId_whenPayloadMissing() {
        PluginCommand command = new PluginCommand(
                PluginAction.INITIATE_CHECKOUT,
                Map.of(),
                "fallback-sess", "tenant-1", "corr-700", Instant.now()
        );

        PluginResponse response = handler.execute(command);

        assertEquals(PluginResponseStatus.SUCCESS, response.status());
        assertNotNull(response.data().get("checkout_session_id"));
    }
}
