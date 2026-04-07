package test.java.com.vnova.core.llm;

import com.vnova.ai.config.LlmProperties;
import com.vnova.contracts.llm.LLMRequest;
import com.vnova.contracts.llm.LLMResponse;
import com.vnova.contracts.llm.LLMService;
import com.vnova.core.CorePlatformApplication;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for deterministic LLM execution.
 * 
 * Verifies that when deterministic mode is enabled, the same input
 * produces the same output across multiple invocations.
 */
@SpringBootTest(classes = CorePlatformApplication.class)
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "vnova.llm.deterministic=true",
        "vnova.llm.api-key=test-key",
        "vnova.llm.model=test-model",
        "vnova.llm.max-tokens=1000",
        "vnova.llm.temperature=0.0",
        "vnova.llm.request-timeout-ms=5000"
})
class DeterministicLLMIntegrationTest {

    @Autowired
    private LLMService llmService;

    @Autowired
    private LlmProperties llmProperties;

    @Test
    void deterministic_mode_is_enabled() {
        assertTrue(llmProperties.getDeterministic(), "Deterministic mode should be enabled");
    }

    @Test
    void same_input_produces_same_output_in_deterministic_mode() {
        String prompt = "Test prompt for deterministic output";
        String sessionId = "session-123";

        // First invocation
        LLMRequest request1 = LLMRequest.of(prompt);
        request1.setSessionId(sessionId);
        LLMResponse response1 = llmService.generate(request1);

        // Second invocation with identical input
        LLMRequest request2 = LLMRequest.of(prompt);
        request2.setSessionId(sessionId);
        LLMResponse response2 = llmService.generate(request2);

        // Both should have deterministic content
        assertNotNull(response1.getContent(), "First response should have content");
        assertNotNull(response2.getContent(), "Second response should have content");

        // In deterministic mode, same input should produce same output
        assertEquals(response1.getContent(), response2.getContent(),
                "Same input should produce identical output in deterministic mode");
    }

    @Test
    void different_sessions_produce_different_outputs() {
        String prompt = "Test prompt for different sessions";

        // First invocation with session-1
        LLMRequest request1 = LLMRequest.of(prompt);
        request1.setSessionId("session-1");
        LLMResponse response1 = llmService.generate(request1);

        // Second invocation with session-2
        LLMRequest request2 = LLMRequest.of(prompt);
        request2.setSessionId("session-2");
        LLMResponse response2 = llmService.generate(request2);

        // Different sessions should produce different outputs (different seeds)
        assertNotEquals(response1.getContent(), response2.getContent(),
                "Different sessions should produce different outputs");
    }

    @Test
    void different_prompts_produce_different_outputs() {
        String sessionId = "session-test";

        // First invocation with prompt-1
        LLMRequest request1 = LLMRequest.of("First test prompt");
        request1.setSessionId(sessionId);
        LLMResponse response1 = llmService.generate(request1);

        // Second invocation with prompt-2
        LLMRequest request2 = LLMRequest.of("Second different prompt");
        request2.setSessionId(sessionId);
        LLMResponse response2 = llmService.generate(request2);

        // Different prompts should produce different outputs (different seeds)
        assertNotEquals(response1.getContent(), response2.getContent(),
                "Different prompts should produce different outputs");
    }

    @Test
    void response_contains_deterministic_marker() {
        LLMRequest request = LLMRequest.of("Test deterministic marker");
        request.setSessionId("session-marker-test");
        LLMResponse response = llmService.generate(request);

        assertTrue(response.getContent().contains("DETERMINISTIC-MODE"),
                "Response should contain deterministic mode marker indicating seed-based generation");
    }

    @Test
    void explicit_seed_overrides_computed_seed() {
        String prompt = "Test explicit seed";

        // Request with explicit seed
        LLMRequest request1 = new LLMRequest(prompt, null, "session-1", null, 1000, 0.0, null);
        request1.withDeterministicSeed(42L);
        LLMResponse response1 = llmService.generate(request1);

        // Same explicit seed should produce same output
        LLMRequest request2 = new LLMRequest(prompt, null, "session-2", null, 1000, 0.0, null);
        request2.withDeterministicSeed(42L);
        LLMResponse response2 = llmService.generate(request2);

        // Both should have the same content because the seed is explicitly the same
        assertEquals(response1.getContent(), response2.getContent(),
                "Explicit same seed should produce identical output regardless of session");
    }
}
