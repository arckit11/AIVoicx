package com.voixnova.core.actions.validation;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.voixnova.core.actions.ActionType;
import com.voixnova.core.actions.exception.InvalidParameterTypeException;
import com.voixnova.core.actions.exception.MissingParameterException;
import com.voixnova.core.actions.schema.ActionPayloadSchemaRegistry;

class ActionPayloadValidationServiceTest {

    private ActionPayloadValidationService validationService;

    @BeforeEach
    void setUp() {
        validationService = new ActionPayloadValidationService(new ActionPayloadSchemaRegistry());
    }

    @Test
    void validatePayload_acceptsValidPayload() {
        assertDoesNotThrow(() -> validationService.validatePayload(
                ActionType.CART_ADD,
                Map.of("sku_id", "SKU-1", "quantity", 2)));
    }

    @Test
    void validatePayload_rejectsMissingFields() {
        MissingParameterException ex = assertThrows(
                MissingParameterException.class,
                () -> validationService.validatePayload(ActionType.ORDER_STATUS, Map.of()));

        assertEquals(java.util.List.of("order_id"), ex.getMissingFields());
    }

    @Test
    void validatePayload_rejectsNullPayloadAsMissingFields() {
        MissingParameterException ex = assertThrows(
                MissingParameterException.class,
                () -> validationService.validatePayload(ActionType.CATALOG_SEARCH, null));

        assertEquals(java.util.List.of("query"), ex.getMissingFields());
    }

    @Test
    void validatePayload_rejectsWrongFieldType() {
        InvalidParameterTypeException ex = assertThrows(
                InvalidParameterTypeException.class,
                () -> validationService.validatePayload(
                        ActionType.CART_ADD,
                        Map.of("sku_id", "SKU-1", "quantity", "two")));

        assertEquals("quantity", ex.getParameterName());
        assertEquals("Number", ex.getExpectedType());
        assertEquals("String", ex.getActualType());
    }
}
