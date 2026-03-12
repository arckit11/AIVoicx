package com.voixnova.core.actions.validation;

import com.voixnova.core.actions.ActionType;
import com.voixnova.core.actions.exception.MissingParameterException;
import com.voixnova.core.actions.schema.ActionPayloadSchemaRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ActionPayloadValidationServiceTest {

    private ActionPayloadValidationService payloadValidationService;

    @BeforeEach
    void setUp() {
        ActionPayloadSchemaRegistry schemaRegistry = new ActionPayloadSchemaRegistry();
        payloadValidationService = new ActionPayloadValidationService(schemaRegistry);
    }

    @Test
    void validPayload_shouldPass() {
        // CART_ADD requires: sku_id, quantity
        Map<String, Object> payload = new HashMap<>();
        payload.put("sku_id", "SKU-12345");
        payload.put("quantity", 2);

        assertDoesNotThrow(() ->
                payloadValidationService.validatePayload(ActionType.CART_ADD, payload));
    }

    @Test
    void missingParameter_shouldThrowException() {
        // CART_ADD requires: sku_id, quantity — only sku_id supplied
        Map<String, Object> payload = new HashMap<>();
        payload.put("sku_id", "SKU-12345");

        MissingParameterException ex = assertThrows(MissingParameterException.class, () ->
                payloadValidationService.validatePayload(ActionType.CART_ADD, payload));

        assertTrue(ex.getMissingFields().contains("quantity"),
                "Exception should report 'quantity' as missing");
    }

    @Test
    void emptyPayload_shouldThrowException() {
        // CART_ADD requires: sku_id, quantity — nothing supplied
        Map<String, Object> payload = new HashMap<>();

        MissingParameterException ex = assertThrows(MissingParameterException.class, () ->
                payloadValidationService.validatePayload(ActionType.CART_ADD, payload));

        assertTrue(ex.getMissingFields().contains("sku_id"),
                "Exception should report 'sku_id' as missing");
        assertTrue(ex.getMissingFields().contains("quantity"),
                "Exception should report 'quantity' as missing");
    }
}
