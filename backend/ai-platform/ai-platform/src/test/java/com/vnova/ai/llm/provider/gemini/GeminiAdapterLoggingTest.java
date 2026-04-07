package com.vnova.ai.llm.provider.gemini;

import com.vnova.ai.llm.api.LlmRequest;
import com.vnova.ai.llm.support.RequestContext;
import com.vnova.ai.llm.support.RequestContextHolder;
import com.vnova.ai.logging.ModelRoutingLogger;
import com.vnova.ai.llm.api.LlmResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration-style test for GeminiAdapter with ModelRoutingLogger.
 * Uses dummy response mode (no API key needed).
 */
class GeminiAdapterLoggingTest {

    private GeminiAdapter adapter;
    private ModelRoutingLogger routingLogger;

    @BeforeEach
    void setup() {
        // Initialize the real adapter (dummy mode)
        adapter = new GeminiAdapter(null); // null API key is fine for dummy
        routingLogger = new ModelRoutingLogger();

        // Set a dummy RequestContext
        RequestContextHolder.set(new RequestContext(
                "tenant1",
                "session1",
                "request1",
                "generateText",
                "chat"
        ));
    }

    @AfterEach
    void cleanup() {
        // Clear ThreadLocal context after test
        RequestContextHolder.clear();
    }

    @Test
void testLoggingDummyResponse() {
    // Prepare dummy request
    LlmRequest request = new LlmRequest(
            "tenant1",
            "session1",
            "request1",
            "chat",
            "gemini-pro",
            "Hello, Gemini!",
            Collections.emptyMap()
    );

    // Generate dummy response
    LlmResponse response = adapter.generate(request);

    // Log request and response
    routingLogger.logRequest(request);
    routingLogger.logResponse(request, response); // ✅ Pass LlmResponse

    // Assertions
    assertNotNull(response, "Response should not be null");
    assertTrue(response.responseText().contains("dummy response"), "Response should contain dummy text");

    System.out.println("Logged request and response to DB successfully for tenant: " + request.tenantId());
}
}
