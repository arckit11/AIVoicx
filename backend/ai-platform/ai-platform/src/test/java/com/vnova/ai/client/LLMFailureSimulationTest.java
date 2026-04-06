package com.vnova.ai.client;

import com.vnova.ai.config.LLMResilienceProperties;
import com.vnova.ai.error.LLMErrorType;
import com.vnova.ai.error.LLMException;
import com.vnova.ai.error.LLMTimeoutException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import java.net.UnknownHostException;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Validates the LLM abstraction layer's graceful failure handling.
 *
 * <p>
 * This test suite builds the complete production-like LLM client stack:
 * {@code Mock Adapter -> Timeout Layer -> Safe Error Normalisation -> Retry Layer}.
 * </p>
 *
 * <p>
 * It simulates external failures (network errors, rate limits, timeouts,
 * invalid responses) and verifies that:
 * <ol>
 * <li>Raw provider errors never leak to the platform.</li>
 * <li>Errors are accurately categorised into {@link LLMErrorType}s.</li>
 * <li>Transient errors are retried according to configuration.</li>
 * <li>Non-retryable errors fail immediately without retries.</li>
 * <li>Platform execution continues gracefully (no crashes).</li>
 * <li>Sensitive prompts/responses are not leaked in error metadata.</li>
 * </ol>
 * </p>
 */
@SuppressWarnings("null")
class LLMFailureSimulationTest {

    private static final String PROVIDER = "simulated-provider";
    private static final String MODEL = "test-model";
    private static final String REQUEST_ID = "req-123";
    private static final Duration TIMEOUT = Duration.ofMillis(200);

    private MockLLMAdapter rawAdapter;
    private LLMClient productionStack;
    private org.springframework.context.ApplicationEventPublisher mockEventPublisher;

    @BeforeEach
    void setUp() {
        rawAdapter = new MockLLMAdapter();
        mockEventPublisher = org.mockito.Mockito.mock(org.springframework.context.ApplicationEventPublisher.class);

        // 1. Timeout layer
        LLMClient timeoutClient = new TimeoutLLMClient(rawAdapter, TIMEOUT);

        // 2. Error Normalisation (Safe) layer — no event publisher (logging only)
        LLMClient safeClient = new SafeLLMClient(timeoutClient);

        // 3. Retry layer with resilience config + event publisher for final failure
        LLMResilienceProperties resilienceProps = new LLMResilienceProperties();
        resilienceProps.setRetryAttempts(2);
        resilienceProps.setRetryDelayMillis(10);

        productionStack = new RetryableLLMClient(safeClient, resilienceProps, mockEventPublisher);
    }

    private LLMRequest testRequest() {
        return LLMRequest.builder()
                .model(MODEL)
                .messages(List.of(new LLMRequest.Message("user", "Top secret prompt here")))
                .requestId(REQUEST_ID)
                .build();
    }

    // ─────────────────────────────────────────────────────────────
    // 1. Network Failure Simulation
    // ─────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Simulate Network Failure (DNS/Connect) -> NETWORK_ERROR with Retries")
    void simulateNetworkFailure_ShouldRetryAndReturnNetworkError() {
        AtomicInteger invocationCount = new AtomicInteger();
        rawAdapter.setBehavior(req -> {
            invocationCount.incrementAndGet();
            return Mono.error(new UnknownHostException("api.provider.com: unknown host"));
        });

        StepVerifier.create(productionStack.invoke(testRequest()))
                .expectErrorSatisfies(error -> {
                    assertInstanceOf(LLMException.class, error);
                    LLMException ex = (LLMException) error;
                    assertEquals(LLMErrorType.NETWORK_ERROR, ex.errorType());
                    assertEquals(503, ex.httpStatus());
                    assertEquals(PROVIDER, ex.provider());
                    assertEquals(MODEL, ex.model());
                    assertEquals(REQUEST_ID, ex.requestId());
                    // Assert no raw prompt exists in the error message
                    assertFalse(ex.getMessage().contains("Top secret prompt here"),
                            "Error message must not leak sensitive prompt data");
                })
                .verify(Duration.ofSeconds(2));

        // 1 initial call + 2 retries = 3 total invocations
        assertEquals(3, invocationCount.get(), "Should attempt exactly 3 times due to 2 retries");
    }

    // ─────────────────────────────────────────────────────────────
    // 2. Rate Limit Simulation
    // ─────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Simulate Rate Limit (HTTP 429) -> RATE_LIMIT with Retries")
    void simulateRateLimit_ShouldRetryAndReturnRateLimitError() {
        AtomicInteger invocationCount = new AtomicInteger();
        rawAdapter.setBehavior(req -> {
            invocationCount.incrementAndGet();
            return Mono.error(new RuntimeException("WebClient block: HTTP 429 Too Many Requests"));
        });

        StepVerifier.create(productionStack.invoke(testRequest()))
                .expectErrorSatisfies(error -> {
                    assertInstanceOf(LLMException.class, error);
                    LLMException ex = (LLMException) error;
                    assertEquals(LLMErrorType.RATE_LIMIT, ex.errorType());
                    assertEquals(429, ex.httpStatus());
                    assertTrue(ex.isRetryable());
                })
                .verify(Duration.ofSeconds(2));

        assertEquals(3, invocationCount.get(), "Rate limits are retryable");
    }

    @Test
    @DisplayName("Simulate Graceful Recovery: Rate Limit then Success")
    void simulateRateLimitRecovery_ShouldCompleteSuccessfully() {
        AtomicInteger invocationCount = new AtomicInteger();
        rawAdapter.setBehavior(req -> {
            int current = invocationCount.incrementAndGet();
            if (current <= 2) {
                // Fail twice with rate limit
                return Mono.error(new RuntimeException("429 Rate Limit"));
            }
            // Succeed on the 3rd attempt
            return Mono.just(LLMResponse.builder()
                    .content("Successfully recovered")
                    .provider(PROVIDER)
                    .model(MODEL)
                    .build());
        });

        StepVerifier.create(productionStack.invoke(testRequest()))
                .expectNextMatches(response -> "Successfully recovered".equals(response.content()))
                .verifyComplete();

        assertEquals(3, invocationCount.get(), "Should recover on the 3rd attempt");
    }

    // ─────────────────────────────────────────────────────────────
    // 3. Timeout Simulation
    // ─────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Simulate Hanging Provider -> LLMTimeoutException with Retries")
    void simulateTimeout_ShouldEnforceTimeoutAndRetry() {
        AtomicInteger invocationCount = new AtomicInteger();
        rawAdapter.setBehavior(req -> {
            invocationCount.incrementAndGet();
            // Provider hangs indefinitely
            return Mono.never();
        });

        StepVerifier.create(productionStack.invoke(testRequest()))
                .expectErrorSatisfies(error -> {
                    assertInstanceOf(LLMTimeoutException.class, error);
                    LLMTimeoutException copy = (LLMTimeoutException) error;
                    assertEquals(LLMErrorType.TIMEOUT, copy.errorType());
                    assertEquals(TIMEOUT, copy.configuredTimeout());
                })
                // Verification will take longer as it has to timeout 3 times
                .verify(Duration.ofSeconds(2));

        assertEquals(3, invocationCount.get(), "Timeouts should be retried");
    }

    // ─────────────────────────────────────────────────────────────
    // 4. Invalid/Malformed Response Simulation
    // ─────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Simulate Empty Response Content -> INVALID_RESPONSE (No Retries)")
    void simulateEmptyResponse_ShouldFailImmediately() {
        AtomicInteger invocationCount = new AtomicInteger();
        rawAdapter.setBehavior(req -> {
            invocationCount.incrementAndGet();
            return Mono.just(LLMResponse.builder()
                    .content("  ") // Blank, technically illegal
                    .provider(PROVIDER)
                    .model(MODEL)
                    .build());
        });

        StepVerifier.create(productionStack.invoke(testRequest()))
                .expectErrorSatisfies(error -> {
                    assertInstanceOf(LLMException.class, error);
                    LLMException ex = (LLMException) error;
                    assertEquals(LLMErrorType.INVALID_RESPONSE, ex.errorType());
                    // Invalid response is a hard failure, retries won't fix it
                    assertFalse(ex.isRetryable());
                })
                .verify(Duration.ofSeconds(2));

        assertEquals(1, invocationCount.get(), "Non-retryable errors should fail immediately without retries");
    }

    @Test
    @DisplayName("Simulate Parse Failure -> INVALID_RESPONSE (No Retries)")
    void simulateParseFailure_ShouldFailImmediately() {
        AtomicInteger invocationCount = new AtomicInteger();
        rawAdapter.setBehavior(req -> {
            invocationCount.incrementAndGet();
            return Mono.error(new IllegalArgumentException("Missing required token_usage field"));
        });

        StepVerifier.create(productionStack.invoke(testRequest()))
                .expectErrorSatisfies(error -> {
                    LLMException ex = (LLMException) error;
                    assertEquals(LLMErrorType.INVALID_RESPONSE, ex.errorType());
                })
                .verify(Duration.ofSeconds(2));

        assertEquals(1, invocationCount.get(), "Contract violations fail immediately");
    }

    // ─────────────────────────────────────────────────────────────
    // 5. Authentication Failure Simulation
    // ─────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Simulate Auth Error (HTTP 401) -> AUTHENTICATION_ERROR (No Retries)")
    void simulateAuthError_ShouldFailImmediately() {
        AtomicInteger invocationCount = new AtomicInteger();
        rawAdapter.setBehavior(req -> {
            invocationCount.incrementAndGet();
            return Mono.error(new RuntimeException("HTTP 401 Unauthorized - Invalid API Key"));
        });

        StepVerifier.create(productionStack.invoke(testRequest()))
                .expectErrorSatisfies(error -> {
                    LLMException ex = (LLMException) error;
                    assertEquals(LLMErrorType.AUTHENTICATION_ERROR, ex.errorType());
                    assertFalse(ex.isRetryable());
                })
                .verify(Duration.ofSeconds(2));

        assertEquals(1, invocationCount.get(), "Auth failures fail immediately");
    }

    // ─────────────────────────────────────────────────────────────
    // 6. Unhandled Provider Error Simulation
    // ─────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Simulate Unknown Provider 500 Error -> PROVIDER_ERROR with Retries")
    void simulateUnknownProviderError_ShouldCategorizeAsProviderError() {
        AtomicInteger invocationCount = new AtomicInteger();
        rawAdapter.setBehavior(req -> {
            invocationCount.incrementAndGet();
            return Mono
                    .error(new RuntimeException("HTTP 500 Internal Server Error: The model is currently overloaded"));
        });

        StepVerifier.create(productionStack.invoke(testRequest()))
                .expectErrorSatisfies(error -> {
                    LLMException ex = (LLMException) error;
                    assertEquals(LLMErrorType.PROVIDER_ERROR, ex.errorType());
                    assertTrue(ex.isRetryable());
                })
                .verify(Duration.ofSeconds(2));

        assertEquals(3, invocationCount.get(), "Provider 5xx errors should be retried");
    }

    // ─────────────────────────────────────────────────────────────
    // 7. Event Emission & Observability Integration Simulation
    // ─────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Simulate Error Context Event Emission -> Platform Publisher Non-Blocking")
    @SuppressWarnings("null")
    void simulateErrorContext_ShouldEmitValidPlatformEvent() {
        // Setup raw provider to just throw a dumb illegal state exception
        rawAdapter.setBehavior(req -> Mono.error(new IllegalStateException("Hardware fault")));

        // Map session bounds inside Reactor contextual pipeline mapping explicitly
        StepVerifier.create(productionStack.invoke(testRequest())
                .contextWrite(reactor.util.context.Context.of(
                        "tenantId", "TENANT_777",
                        "sessionId", "SESSION_999")))
                .expectError(LLMException.class)
                .verify(Duration.ofSeconds(2));

        org.mockito.ArgumentCaptor<com.vnova.ai.event.LLMErrorEvent> captor = org.mockito.ArgumentCaptor
                .forClass(com.vnova.ai.event.LLMErrorEvent.class);

        // At least one error will be published because the system retries 50x classes
        // explicitly twice (1+2=3 total drops).
        org.mockito.Mockito.verify(mockEventPublisher, org.mockito.Mockito.atLeastOnce())
                .publishEvent(captor.capture());

        com.vnova.ai.event.LLMErrorEvent capturedEvent = captor.getValue();

        // Assert exactly matching constraints mapped statically off LLM abstraction
        // configurations.
        assertEquals("LLM_ERROR_EVENT", capturedEvent.getEventType());
        assertEquals("TENANT_777", capturedEvent.tenantId());
        assertEquals("SESSION_999", capturedEvent.sessionId());
        assertEquals(PROVIDER, capturedEvent.provider());
        assertEquals(MODEL, capturedEvent.model());
        assertEquals(LLMErrorType.PROVIDER_ERROR, capturedEvent.errorType());
        assertEquals(REQUEST_ID, capturedEvent.correlationId());
        assertNotNull(capturedEvent.timestamp());

        // Confirm pure boundary shielding
        assertNotNull(capturedEvent.errorMessage());
        assertFalse(capturedEvent.errorMessage().contains("Top secret prompt here"));
    }

    // ─────────────────────────────────────────────────────────────
    // Mock / Stub LLM Adapter implementation
    // ─────────────────────────────────────────────────────────────

    private static class MockLLMAdapter implements LLMClient {

        private java.util.function.Function<LLMRequest, Mono<LLMResponse>> behavior = req -> Mono.just(
                LLMResponse.builder().content("Default mock response").provider(PROVIDER).model(req.model()).build());

        void setBehavior(java.util.function.Function<LLMRequest, Mono<LLMResponse>> behavior) {
            this.behavior = behavior;
        }

        @Override
        public Mono<LLMResponse> invoke(LLMRequest request) {
            return behavior.apply(request);
        }

        @Override
        public String providerName() {
            return PROVIDER;
        }
    }
}
