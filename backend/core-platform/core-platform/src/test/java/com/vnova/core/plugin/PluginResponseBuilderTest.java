package com.vnova.core.plugin;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.vnova.contracts.plugin.PluginAction;
import com.vnova.contracts.plugin.PluginCommand;
import com.vnova.contracts.plugin.PluginResponse;
import com.vnova.contracts.plugin.PluginResponseStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class PluginResponseBuilderTest {

    private PluginResponseBuilder builder;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        builder = new PluginResponseBuilder();
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    @Test
    void buildSuccess_shouldGenerateValidResponse() throws Exception {
        PluginCommand command = new PluginCommand(
                PluginAction.CATALOG_SEARCH,
                Map.of("query", "test"),
                "sess-1",
                "tenant-1",
                "corr-123",
                Instant.now()
        );

        Map<String, Object> data = Map.of("result", "ok");
        PluginResponse response = builder.buildSuccess(command, data);

        assertEquals(PluginResponseStatus.SUCCESS, response.status());
        assertEquals(PluginAction.CATALOG_SEARCH, response.action());
        assertEquals("corr-123", response.correlationId());
        assertNotNull(response.timestamp());
        assertEquals(data, response.data());
        assertNull(response.errorCode());
        assertNull(response.errorMessage());

        // Verify JSON serialization (ISO 8601, camelCase keys)
        String json = objectMapper.writeValueAsString(response);
        com.fasterxml.jackson.databind.JsonNode root = objectMapper.readTree(json);
        assertEquals("corr-123", root.get("correlationId").asText());
        assertTrue(root.has("errorCode") && root.get("errorCode").isNull());
        assertTrue(root.get("timestamp").asText().contains("T"));
    }

    @Test
    void buildFailure_shouldGenerateValidResponse() throws Exception {
        PluginCommand command = new PluginCommand(
                PluginAction.CART_ADD,
                Map.of(),
                "sess-1",
                "tenant-1",
                "corr-456",
                Instant.now()
        );

        PluginResponse response = builder.buildFailure(command, "TEST_ERR", "Test message");

        assertEquals(PluginResponseStatus.FAILURE, response.status());
        assertEquals(PluginAction.CART_ADD, response.action());
        assertEquals("corr-456", response.correlationId());
        assertNotNull(response.timestamp());
        assertTrue(response.data().isEmpty());
        assertEquals("TEST_ERR", response.errorCode());
        assertEquals("Test message", response.errorMessage());

        // Verify JSON serialization
        String json = objectMapper.writeValueAsString(response);
        com.fasterxml.jackson.databind.JsonNode root = objectMapper.readTree(json);
        assertEquals("corr-456", root.get("correlationId").asText());
        assertEquals("TEST_ERR", root.get("errorCode").asText());
        assertEquals("Test message", root.get("errorMessage").asText());
        assertTrue(root.get("timestamp").asText().contains("T"));
    }

    @Test
    void handleNullCommandGracefully() {
        PluginResponse response = builder.buildFailure(null, "NO_CMD", "Missing command");
        assertEquals(PluginResponseStatus.FAILURE, response.status());
        assertNull(response.action());
        assertEquals("UNKNOWN", response.correlationId());
        assertNotNull(response.timestamp());
        assertEquals("NO_CMD", response.errorCode());
    }
}
