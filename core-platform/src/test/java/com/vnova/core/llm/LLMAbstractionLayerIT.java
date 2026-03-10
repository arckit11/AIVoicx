package com.vnova.core.llm;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.NoSuchBeanDefinitionException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;

import com.vnova.contracts.llm.LLMAdapter;
import com.vnova.contracts.llm.LLMProvider;
import com.vnova.contracts.llm.LLMRequest;
import com.vnova.contracts.llm.LLMResponse;
import com.vnova.contracts.llm.LLMService;
import com.vnova.core.llm.internal.DefaultLLMService;
import com.vnova.core.llm.internal.LLMAdapterFactory;

/**
 * Integration tests for the LLM abstraction layer.
 *
 * <p>
 * Boots a minimal Spring context that wires {@link LLMConfiguration}
 * with two stub adapters (Gemini + OpenAI), then verifies:
 * </p>
 * <ol>
 * <li><b>Adapter selection</b> — the factory picks the correct adapter
 * based on the configured provider</li>
 * <li><b>Response standardization</b> — every response has content,
 * providerName, latencyMs, and tokenUsage guaranteed</li>
 * <li><b>Encapsulation</b> — only {@link LLMService} is exposed as a
 * public bean; internal classes stay internal</li>
 * </ol>
 */
class LLMAbstractionLayerIT {

    // ── Stub adapters ───────────────────────────────────────────

    /**
     * Gemini stub — returns a fixed response with NO provider name and NO token
     * usage.
     */
    static class StubGeminiAdapter implements LLMAdapter {
        boolean wasCalled = false;

        @Override
        public LLMProvider getProvider() {
            return LLMProvider.GEMINI;
        }

        @Override
        public LLMResponse generate(LLMRequest request) {
            wasCalled = true;
            // Intentionally incomplete response — service layer must standardize.
            LLMResponse response = new LLMResponse();
            response.setContent("Gemini says: " + request.getPrompt());
            response.setModel("gemini-2.0-flash");
            // providerName intentionally left blank
            // tokenUsage intentionally left null
            // latencyMs intentionally left at 0
            return response;
        }

        @Override
        public java.util.concurrent.CompletableFuture<LLMResponse> generateAsync(LLMRequest request) {
            return java.util.concurrent.CompletableFuture.supplyAsync(() -> generate(request));
        }
    }

    /** OpenAI stub — returns a fully-populated response. */
    static class StubOpenAiAdapter implements LLMAdapter {
        boolean wasCalled = false;

        @Override
        public LLMProvider getProvider() {
            return LLMProvider.OPENAI;
        }

        @Override
        public LLMResponse generate(LLMRequest request) {
            wasCalled = true;
            LLMResponse response = new LLMResponse();
            response.setContent("OpenAI says: " + request.getPrompt());
            response.setModel("gpt-4o");
            response.setProviderName("OpenAI");
            response.setTokenUsage(LLMResponse.TokenUsage.of(50, 30));
            response.setLatencyMs(999L); // adapter-reported; should be overwritten
            return response;
        }

        @Override
        public java.util.concurrent.CompletableFuture<LLMResponse> generateAsync(LLMRequest request) {
            return java.util.concurrent.CompletableFuture.supplyAsync(() -> generate(request));
        }
    }

    /** Slow stub — blocks for 10 seconds to trigger timeouts. */
    static class StubSlowAdapter implements LLMAdapter {
        @Override
        public LLMProvider getProvider() {
            return LLMProvider.LOCAL_MODEL;
        }

        @Override
        public LLMResponse generate(LLMRequest request) {
            try {
                Thread.sleep(10000); // Wait 10s (violates 5s max)
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return new LLMResponse();
        }

        @Override
        public java.util.concurrent.CompletableFuture<LLMResponse> generateAsync(LLMRequest request) {
            return java.util.concurrent.CompletableFuture.supplyAsync(() -> generate(request));
        }
    }

    // ── Test configuration ──────────────────────────────────────

    @Configuration
    @Import(LLMConfiguration.class)
    static class TestConfig {
        @Bean
        StubGeminiAdapter stubGeminiAdapter() {
            return new StubGeminiAdapter();
        }

        @Bean
        StubOpenAiAdapter stubOpenAiAdapter() {
            return new StubOpenAiAdapter();
        }

        @Bean
        StubSlowAdapter stubSlowAdapter() {
            return new StubSlowAdapter();
        }
    }

    // ═══════════════════════════════════════════════════════════
    // Test Suite 1: Gemini selected as active provider
    // ═══════════════════════════════════════════════════════════

    @Nested
    @DisplayName("When vnova.llm.provider=GEMINI")
    @SpringBootTest(classes = TestConfig.class)
    @TestPropertySource(properties = "vnova.llm.provider=GEMINI")
    class GeminiProviderTests {

        @Autowired
        private LLMService llmService;

        @Autowired
        private StubGeminiAdapter geminiAdapter;

        @Autowired
        private StubOpenAiAdapter openAiAdapter;

        @Autowired
        private ApplicationContext context;

        // ── Adapter selection ───────────────────────────────────

        @Test
        @DisplayName("Factory selects the Gemini adapter and routes calls to it")
        void geminiAdapterIsSelected() {
            LLMRequest request = LLMRequest.of("What is 2+2?");
            llmService.generate(request);

            assertTrue(geminiAdapter.wasCalled, "Gemini adapter should have been called");
            assertFalse(openAiAdapter.wasCalled, "OpenAI adapter should NOT have been called");
        }

        // ── Standardized response format ────────────────────────

        @Test
        @DisplayName("Response has content even when adapter returns minimal data")
        void responseHasContent() {
            LLMResponse response = llmService.generate(LLMRequest.of("Hello"));
            assertNotNull(response.getContent());
            assertTrue(response.getContent().contains("Gemini says:"));
        }

        @Test
        @DisplayName("Response has providerName auto-filled when adapter leaves it blank")
        void responseHasProviderName() {
            LLMResponse response = llmService.generate(LLMRequest.of("Hello"));
            assertNotNull(response.getProviderName());
            assertEquals("GEMINI", response.getProviderName());
        }

        @Test
        @DisplayName("Response has tokenUsage defaulted to zeros when adapter returns null")
        void responseHasTokenUsage() {
            LLMResponse response = llmService.generate(LLMRequest.of("Hello"));
            assertNotNull(response.getTokenUsage(), "tokenUsage must never be null");
            assertEquals(0, response.getTokenUsage().getTotalTokens());
        }

        @Test
        @DisplayName("Response has latencyMs set by the service layer (not adapter)")
        void responseHasLatencyMs() {
            LLMResponse response = llmService.generate(LLMRequest.of("Hello"));
            // Service measures real latency; it should be >= 0
            assertTrue(response.getLatencyMs() >= 0, "latencyMs should be >= 0");
        }

        // ── Platform encapsulation ──────────────────────────────

        @Test
        @DisplayName("LLMService bean is available in the application context")
        void llmServiceBeanIsExposed() {
            assertNotNull(context.getBean(LLMService.class));
        }

        @Test
        @DisplayName("DefaultLLMService is NOT directly registered as a named bean")
        void defaultLLMServiceIsNotDirectlyExposed() {
            // DefaultLLMService exists in the context (as the LLMService impl),
            // but it should NOT be registered under its own class name — only
            // via the LLMService interface.
            assertThrows(NoSuchBeanDefinitionException.class,
                    () -> context.getBean("defaultLLMService"));
        }

        @Test
        @DisplayName("Injected LLMService is an instance of DefaultLLMService (internal)")
        void llmServiceIsDefaultImpl() {
            assertInstanceOf(DefaultLLMService.class, llmService);
        }
    }

    // ═══════════════════════════════════════════════════════════
    // Test Suite 2: OpenAI selected as active provider
    // ═══════════════════════════════════════════════════════════

    @Nested
    @DisplayName("When vnova.llm.provider=OPENAI")
    @SpringBootTest(classes = TestConfig.class)
    @TestPropertySource(properties = "vnova.llm.provider=OPENAI")
    class OpenAiProviderTests {

        @Autowired
        private LLMService llmService;

        @Autowired
        private StubGeminiAdapter geminiAdapter;

        @Autowired
        private StubOpenAiAdapter openAiAdapter;

        @Test
        @DisplayName("Factory selects the OpenAI adapter when configured")
        void openAiAdapterIsSelected() {
            LLMRequest request = LLMRequest.of("Explain gravity");
            llmService.generate(request);

            assertTrue(openAiAdapter.wasCalled, "OpenAI adapter should have been called");
            assertFalse(geminiAdapter.wasCalled, "Gemini adapter should NOT have been called");
        }

        @Test
        @DisplayName("Response preserves adapter-provided values when present")
        void responsePreservesAdapterValues() {
            LLMResponse response = llmService.generate(LLMRequest.of("Hello"));

            assertEquals("OpenAI", response.getProviderName());
            assertEquals("gpt-4o", response.getModel());
            assertNotNull(response.getTokenUsage());
            assertEquals(80, response.getTokenUsage().getTotalTokens()); // 50 + 30
        }

        @Test
        @DisplayName("latencyMs is overwritten by service layer even when adapter sets it")
        void latencyIsServiceMeasured() {
            LLMResponse response = llmService.generate(LLMRequest.of("Hello"));

            // Adapter sets 999ms, but service should overwrite with real measurement
            // The real call is near-instant with a stub, so it should be < 999
            assertTrue(response.getLatencyMs() < 999,
                    "latencyMs should be service-measured, not adapter-reported (999ms)");
        }
    }

    // ═══════════════════════════════════════════════════════════
    // Test Suite 3: Async Timeout Protection
    // ═══════════════════════════════════════════════════════════

    @Nested
    @DisplayName("When adapter takes too long")
    @SpringBootTest(classes = TestConfig.class)
    @TestPropertySource(properties = "vnova.llm.provider=ANTHROPIC")
    class TimeoutTests {

        @Autowired
        private LLMService llmService;

        @Test
        @DisplayName("Async calls time out after 5 seconds")
        void asyncCallsTimeOut() {
            LLMRequest request = LLMRequest.of("This will take 10 seconds");

            // We expect the future to complete exceptionally with a timeout error
            var future = llmService.generateAsync(request);

            // Wait up to 6s for the test to pass (fails if it takes the full 10s)
            java.util.concurrent.ExecutionException exception = assertThrows(
                    java.util.concurrent.ExecutionException.class,
                    () -> future.get(6, java.util.concurrent.TimeUnit.SECONDS));

            assertInstanceOf(com.vnova.contracts.llm.LLMException.class, exception.getCause());
            com.vnova.contracts.llm.LLMException llmEx = (com.vnova.contracts.llm.LLMException) exception.getCause();
            assertEquals(com.vnova.contracts.llm.LLMException.ErrorCode.LLM_TIMEOUT, llmEx.getErrorCode());
        }
    }

    // ═══════════════════════════════════════════════════════════
    // Test Suite 3: Adapter factory selection (unit-level, no Spring)
    // ═══════════════════════════════════════════════════════════

    @Nested
    @DisplayName("LLMAdapterFactory adapter selection")
    class FactorySelectionTests {

        @Test
        @DisplayName("Factory returns the correct adapter for each provider")
        void factoryReturnsCorrectAdapter() {
            StubGeminiAdapter gemini = new StubGeminiAdapter();
            StubOpenAiAdapter openai = new StubOpenAiAdapter();

            LLMAdapterFactory factory = new LLMAdapterFactory(List.of(gemini, openai));

            assertSame(gemini, factory.getAdapter(LLMProvider.GEMINI));
            assertSame(openai, factory.getAdapter(LLMProvider.OPENAI));
        }

        @Test
        @DisplayName("Factory throws for unsupported provider")
        void factoryThrowsForUnsupported() {
            LLMAdapterFactory factory = new LLMAdapterFactory(
                    List.of(new StubGeminiAdapter()));

            assertThrows(IllegalArgumentException.class,
                    () -> factory.getAdapter(LLMProvider.LOCAL_MODEL));
        }

        @Test
        @DisplayName("Factory throws for duplicate provider registration")
        void factoryThrowsForDuplicate() {
            assertThrows(IllegalStateException.class, () -> new LLMAdapterFactory(List.of(
                    new StubGeminiAdapter(), new StubGeminiAdapter())));
        }
    }
}
