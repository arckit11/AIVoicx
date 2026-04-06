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

class PluginCommandValidatorTest {

    private PluginCommandValidator validator;
    private PluginResponseBuilder responseBuilder;

    @BeforeEach
    void setUp() {
        responseBuilder = new PluginResponseBuilder();
        validator = new PluginCommandValidator(responseBuilder);
    }

    private PluginCommand validCommand() {
        return new PluginCommand(
                PluginAction.CATALOG_SEARCH,
                Map.of("query", "phone"),
                "session-1",
                "tenant-1",
                "corr-001",
                Instant.now()
        );
    }

    @Test
    void validCommand_shouldPassValidation() {
        Optional<PluginResponse> result = validator.validate(validCommand());
        assertTrue(result.isEmpty(), "Valid command should pass validation");
    }

    @Test
    void nullCommand_shouldReturnFailure() {
        Optional<PluginResponse> result = validator.validate(null);
        assertTrue(result.isPresent());
        assertEquals(PluginResponseStatus.FAILURE, result.get().status());
        assertEquals("VALIDATION_ERROR", result.get().errorCode());
    }

    @Test
    void nullAction_shouldReturnFailure() {
        PluginCommand cmd = new PluginCommand(
                null, Map.of(), "s", "t", "c", Instant.now());
        Optional<PluginResponse> result = validator.validate(cmd);
        assertTrue(result.isPresent());
        assertEquals("VALIDATION_ERROR", result.get().errorCode());
        assertTrue(result.get().errorMessage().contains("action"));
    }

    @Test
    void blankCorrelationId_shouldReturnFailure() {
        PluginCommand cmd = new PluginCommand(
                PluginAction.CART_ADD, Map.of(), "s", "t", "  ", Instant.now());
        Optional<PluginResponse> result = validator.validate(cmd);
        assertTrue(result.isPresent());
        assertTrue(result.get().errorMessage().contains("correlationId"));
    }

    @Test
    void nullTimestamp_shouldReturnFailure() {
        PluginCommand cmd = new PluginCommand(
                PluginAction.CART_VIEW, Map.of(), "s", "t", "c", null);
        Optional<PluginResponse> result = validator.validate(cmd);
        assertTrue(result.isPresent());
        assertTrue(result.get().errorMessage().contains("timestamp"));
    }

    @Test
    void blankTenantId_shouldReturnFailure() {
        PluginCommand cmd = new PluginCommand(
                PluginAction.ORDER_STATUS, Map.of(), "s", "", "c", Instant.now());
        Optional<PluginResponse> result = validator.validate(cmd);
        assertTrue(result.isPresent());
        assertTrue(result.get().errorMessage().contains("tenantId"));
    }

    @Test
    void correlationIdPropagatedOnFailure() {
        PluginCommand cmd = new PluginCommand(
                null, Map.of(), "s", "t", "trace-42", Instant.now());
        Optional<PluginResponse> result = validator.validate(cmd);
        assertTrue(result.isPresent());
        assertEquals("trace-42", result.get().correlationId());
    }
}
