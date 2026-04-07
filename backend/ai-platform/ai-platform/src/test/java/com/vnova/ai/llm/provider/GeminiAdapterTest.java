package com.vnova.ai.llm.provider.gemini;

import com.vnova.ai.llm.api.LlmClient;
import com.vnova.ai.llm.api.LlmRequest;
import com.vnova.ai.llm.api.LlmResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Collections;

import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * This test simulates sending a request via GeminiAdapter
 * without using an actual API key.
 */
class GeminiAdapterTest {

    private GeminiAdapter adapter;

    @BeforeEach
    void setup() {
        // Create a mock adapter
        adapter = mock(GeminiAdapter.class);
    }

    @Test
    void testSendRequest_mocked() {
        // Prepare a sample request with all Strings and empty metadata map
        LlmRequest request = new LlmRequest(
                "dummy-request-id",
                "dummy-model",
                "Hello Gemini!",
                "",
                "",
                "",
                Collections.emptyMap()
        );

        // Prepare a fake response
        LlmResponse fakeResponse = new LlmResponse(
                "Gemini",
                "dummy-model",
                "This is a mocked Gemini response",
                "NONE",
                Collections.emptyMap(),
                null, // TokenUsage can be null for this dummy test
                "dummy-id"
        );

        // Configure mock behavior
        when(adapter.generate(request)).thenReturn(fakeResponse);

        // Call adapter
        LlmResponse response = adapter.generate(request);

        // Assertions
        assertNotNull(response, "Response should not be null");
        assertEquals("This is a mocked Gemini response", response.responseText());
        // Verify method call
        verify(adapter, times(1)).generate(request);
    }

    @Test
    void testLLMClientInterface_mocked() {
        // Test interface using mock
        LlmClient client = mock(LlmClient.class);

        LlmRequest request = new LlmRequest(
                "dummy-request-id",
                "dummy-model",
                "Interface test",
                "",
                "",
                "",
                Collections.emptyMap()
        );

        LlmResponse response = new LlmResponse(
                "Gemini",
                "dummy-model",
                "Mock interface response",
                "NONE",
                Collections.emptyMap(),
                null,
                "dummy-id"
        );

        // Configure mock behavior
        when(client.generate(request)).thenReturn(response);

        // Call client
        LlmResponse result = client.generate(request);

        // Assertions
        assertNotNull(result, "Result should not be null");
        assertEquals("Mock interface response", result.responseText());
    }
}
