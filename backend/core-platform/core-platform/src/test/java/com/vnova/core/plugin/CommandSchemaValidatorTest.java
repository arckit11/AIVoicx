package com.vnova.core.plugin;

import com.vnova.contracts.plugin.PluginAction;
import com.vnova.contracts.plugin.PluginCommand;
import com.vnova.contracts.plugin.PluginResponse;
import com.vnova.contracts.plugin.PluginResponseStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class CommandSchemaValidatorTest {

    private CommandSchemaValidator validator;

    @BeforeEach
    void setUp() {
        validator = new CommandSchemaValidator(new PluginCommandSchemaRegistry(), new PluginResponseBuilder());
    }

    private PluginCommand command(PluginAction action, Map<String, Object> payload) {
        return new PluginCommand(action, payload, "s1", "t1", "corr-1", Instant.now());
    }

    // ── CATALOG_SEARCH ───────────────────────────────────────────────

    @Test
    void catalogSearch_validPayload_shouldPass() {
        Optional<PluginResponse> result = validator.validate(
                command(PluginAction.CATALOG_SEARCH, Map.of("query", "phone")));
        assertTrue(result.isEmpty());
    }

    @Test
    void catalogSearch_missingQuery_shouldFail() {
        Optional<PluginResponse> result = validator.validate(
                command(PluginAction.CATALOG_SEARCH, Map.of()));
        assertTrue(result.isPresent());
        assertEquals(PluginResponseStatus.FAILURE, result.get().status());
        assertEquals("SCHEMA_VALIDATION_ERROR", result.get().errorCode());
        assertTrue(result.get().errorMessage().contains("query"));
    }

    // ── CART_ADD ──────────────────────────────────────────────────────

    @Test
    void cartAdd_validPayload_shouldPass() {
        Optional<PluginResponse> result = validator.validate(
                command(PluginAction.CART_ADD, Map.of("sku_id", "SKU-1", "quantity", 2)));
        assertTrue(result.isEmpty());
    }

    @Test
    void cartAdd_missingSkuId_shouldFail() {
        Optional<PluginResponse> result = validator.validate(
                command(PluginAction.CART_ADD, Map.of("quantity", 1)));
        assertTrue(result.isPresent());
        assertTrue(result.get().errorMessage().contains("sku_id"));
    }

    @Test
    void cartAdd_missingQuantity_shouldFail() {
        Optional<PluginResponse> result = validator.validate(
                command(PluginAction.CART_ADD, Map.of("sku_id", "SKU-1")));
        assertTrue(result.isPresent());
        assertTrue(result.get().errorMessage().contains("quantity"));
    }

    @Test
    void cartAdd_wrongQuantityType_shouldFail() {
        Optional<PluginResponse> result = validator.validate(
                command(PluginAction.CART_ADD, Map.of("sku_id", "SKU-1", "quantity", "not-a-number")));
        assertTrue(result.isPresent());
        assertEquals("SCHEMA_VALIDATION_ERROR", result.get().errorCode());
        assertTrue(result.get().errorMessage().contains("Number"));
    }

    // ── CART_VIEW ────────────────────────────────────────────────────

    @Test
    void cartView_validPayload_shouldPass() {
        Optional<PluginResponse> result = validator.validate(
                command(PluginAction.CART_VIEW, Map.of("session_id", "sess-123")));
        assertTrue(result.isEmpty());
    }

    @Test
    void cartView_missingSessionId_shouldFail() {
        Optional<PluginResponse> result = validator.validate(
                command(PluginAction.CART_VIEW, Map.of()));
        assertTrue(result.isPresent());
        assertTrue(result.get().errorMessage().contains("session_id"));
    }

    // ── ORDER_STATUS ─────────────────────────────────────────────────

    @Test
    void orderStatus_validPayload_shouldPass() {
        Optional<PluginResponse> result = validator.validate(
                command(PluginAction.ORDER_STATUS, Map.of("order_id", "ORD-100")));
        assertTrue(result.isEmpty());
    }

    @Test
    void orderStatus_missingOrderId_shouldFail() {
        Optional<PluginResponse> result = validator.validate(
                command(PluginAction.ORDER_STATUS, Map.of()));
        assertTrue(result.isPresent());
        assertTrue(result.get().errorMessage().contains("order_id"));
    }

    @Test
    void orderStatus_wrongOrderIdType_shouldFail() {
        Optional<PluginResponse> result = validator.validate(
                command(PluginAction.ORDER_STATUS, Map.of("order_id", 12345)));
        assertTrue(result.isPresent());
        assertEquals("SCHEMA_VALIDATION_ERROR", result.get().errorCode());
        assertTrue(result.get().errorMessage().contains("String"));
    }

    // ── Cross-cutting ────────────────────────────────────────────────

    @Test
    void correlationIdPropagatedOnFailure() {
        PluginCommand cmd = new PluginCommand(
                PluginAction.ORDER_STATUS, Map.of(), "s", "t", "trace-99", Instant.now());
        Optional<PluginResponse> result = validator.validate(cmd);
        assertTrue(result.isPresent());
        assertEquals("trace-99", result.get().correlationId());
    }

    @Test
    void errorResponseContainsAllContractFields() {
        Optional<PluginResponse> result = validator.validate(
                command(PluginAction.CART_ADD, Map.of()));
        assertTrue(result.isPresent());
        PluginResponse r = result.get();
        assertNotNull(r.status());
        assertNotNull(r.errorCode());
        assertNotNull(r.errorMessage());
        assertNotNull(r.correlationId());
        assertNotNull(r.timestamp());
    }
}
