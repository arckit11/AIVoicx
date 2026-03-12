package com.voixnova.core.actions.validation;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ActionValidationServiceTest {

    private ActionValidationService validationService;

    @BeforeEach
    void setUp() {
        validationService = new ActionValidationService();
    }

    @Test
    void validAction_shouldReturnTrue() {
        // Input: "CART_ADD"
        boolean isValid = validationService.isValidAction("CART_ADD");
        assertTrue(isValid, "Action 'CART_ADD' should be valid");
    }

    @Test
    void invalidAction_shouldReturnFalse() {
        // Input: "DELETE_STORE"
        boolean isValid = validationService.isValidAction("DELETE_STORE");
        assertFalse(isValid, "Action 'DELETE_STORE' should be invalid");
    }
}
