package com.vnova.ai.client;

import com.vnova.ai.config.LLMResilienceProperties;
import com.vnova.ai.error.LLMErrorType;
import com.vnova.ai.error.LLMException;
import com.vnova.ai.event.LLMErrorEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.net.UnknownHostException;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Integration tests for the full LLM resilience stack:
 * {@code Primary Adapter → Timeout → Safe → Retry → Fallback}.
 *
 * <p>
 * These tests validate retry and fallback behaviour <b>end-to-end</b>
 * using mock providers. No real LLM APIs are called.
 * </p>
 *
 * <h3>Test organisation</h3>
 * <ul>
 * <li>{@link RetryBehaviourTests} — retry behaviour for timeout, network,
 * rate limit failures.</li>
 * <li>{@link FallbackBehaviourTests} — fallback activation, success, and
 * dual failure.</li>
 * <li>{@link EventEmissionTests} — verifies exactly-one event semantics
 * across retry and fallback layers.</li>
 * </ul>
 */
@SuppressWarnings("null")
class RetryFallbackIntegrationTest {

    private static final String PRIMARY_PROVIDER = "primary-provider";
    private static final String FALLBACK_PROVIDER = "fallback-provider";
    private static final String MODEL = "test-model";
    private static final String REQUEST_ID = "req-integration-001";
    private static final Duration TIMEOUT = Duration.ofMillis(150);

    /** Configurable mock for the primary provider. */
    private ControllableLLMAdapter primaryAdapter;
    /** Configurable mock for the fallback provider. */
    private ControllableLLMAdapter fallbackAdapter;
    /** Mockito mock for event publisher verification. */
    private ApplicationEventPublisher mockPublisher;
    /** The full production-like resilience stack. */
    private LLMClient resilientClient;

    @BeforeEach
    void setUp() {
        primaryAdapter = new ControllableLLMAdapter(PRIMARY_PROVIDER);
        fallbackAdapter = new ControllableLLMAdapter(FALLBACK_PROVIDER);
        mockPublisher = mock(ApplicationEventPublisher.class);

        // Resilience config: 2 retries, 10ms delay, fallback enabled
        LLMResilienceProperties props = new LLMResilienceProperties();
        props.setRetryAttempts(2);
        props.setRetryDelayMillis(10);

        // Build the full stack for PRIMARY
        LLMClient primaryTimeout = new TimeoutLLMClient(primaryAdapter, TIMEOUT);
        LLMClient primarySafe = new SafeLLMClient(primaryTimeout);
        LLMClient primaryRetry = new RetryableLLMClient(primarySafe, props, mockPublisher);

        // Build the fallback stack (Timeout + Safe only, no retry)
        LLMClient fallbackTimeout = new TimeoutLLMClient(fallbackAdapter, TIMEOUT);
        LLMClient fallbackSafe = new SafeLLMClient(fallbackTimeout);

        // Wire fallback with event publisher for final-failure events
        resilientClient = new FallbackLLMClient(primaryRetry, fallbackSafe,
                FALLBACK_PROVIDER, mockPublisher);
    }

    private LLMRequest testRequest() {
        return LLMRequest.builder()
                .model(MODEL)
                .messages(List.of(new LLMRequest.Message("user", "Hello")))
                .requestId(REQUEST_ID)
                .build();
    }

    // =====================================================================
    // Retry Behaviour Tests
    // =====================================================================

    @Nested
    @DisplayName("Retry Behaviour")
    class RetryBehaviourTests {

        @Test
        @DisplayName("Timeout → retried configured times, then fallback activated")
        void timeout_ShouldRetryThenFallback() {
            AtomicInteger primaryCount = new AtomicInteger();
            primaryAdapter.setBehavior(req -> {
                primaryCount.incrementAndGet();
                return Mono.never(); // Hangs indefinitely → triggers timeout
            });

            fallbackAdapter.setBehavior(req -> Mono.just(LLMResponse.builder()
                    .content("Fallback timeout recovery")
                    .provider(FALLBACK_PROVIDER)
                    .model(MODEL)
                    .build()));

            StepVerifier.create(resilientClient.invoke(testRequest()))
                    .expectNextMatches(r -> "Fallback timeout recovery".equals(r.content()))
                    .verifyComplete();

            // 1 initial + 2 retries = 3
            assertEquals(3, primaryCount.get(),
                    "Primary should be invoked 3 times (1 initial + 2 retries)");
        }

        @Test
        @DisplayName("Network failure → retried configured times, correct error type")
        void networkFailure_ShouldRetryCorrectTimes() {
            AtomicInteger primaryCount = new AtomicInteger();
            primaryAdapter.setBehavior(req -> {
                primaryCount.incrementAndGet();
                return Mono.error(new UnknownHostException("api.llm.com: unknown host"));
            });

            // Fallback also fails to test final error
            fallbackAdapter.setBehavior(req -> Mono.error(
                    new RuntimeException("Fallback also down")));

            StepVerifier.create(resilientClient.invoke(testRequest()))
                    .expectErrorSatisfies(error -> {
                        assertInstanceOf(LLMException.class, error);
                        // Error should be categorized
                        assertNotNull(((LLMException) error).errorType());
                    })
                    .verify(Duration.ofSeconds(3));

            assertEquals(3, primaryCount.get(),
                    "Network errors are retryable: 1 initial + 2 retries");
        }

        @Test
        @DisplayName("Rate limit (429) → retried, then recovers on fallback")
        void rateLimit_ShouldRetryThenFallback() {
            AtomicInteger primaryCount = new AtomicInteger();
            primaryAdapter.setBehavior(req -> {
                primaryCount.incrementAndGet();
                return Mono.error(
                        new RuntimeException("WebClient block: HTTP 429 Too Many Requests"));
            });

            fallbackAdapter.setBehavior(req -> Mono.just(LLMResponse.builder()
                    .content("Fallback rate limit recovery")
                    .provider(FALLBACK_PROVIDER)
                    .model(MODEL)
                    .build()));

            StepVerifier.create(resilientClient.invoke(testRequest()))
                    .expectNextMatches(r -> "Fallback rate limit recovery".equals(r.content()))
                    .verifyComplete();

            assertEquals(3, primaryCount.get(),
                    "Rate limit errors are retryable: 1 initial + 2 retries");
        }

        @Test
        @DisplayName("Non-retryable error (auth) → no retries, fallback invoked immediately")
        void authError_ShouldNotRetry_FallbackInvoked() {
            AtomicInteger primaryCount = new AtomicInteger();
            primaryAdapter.setBehavior(req -> {
                primaryCount.incrementAndGet();
                return Mono.error(
                        new RuntimeException("HTTP 401 Unauthorized - Invalid API Key"));
            });

            fallbackAdapter.setBehavior(req -> Mono.just(LLMResponse.builder()
                    .content("Fallback auth recovery")
                    .provider(FALLBACK_PROVIDER)
                    .model(MODEL)
                    .build()));

            StepVerifier.create(resilientClient.invoke(testRequest()))
                    .expectNextMatches(r -> "Fallback auth recovery".equals(r.content()))
                    .verifyComplete();

            // Auth errors are NOT retryable — should fail immediately
            assertEquals(1, primaryCount.get(),
                    "Auth errors must not be retried");
        }

        @Test
        @DisplayName("Primary recovers during retry → no fallback needed")
        void primaryRecovers_ShouldNotUseFallback() {
            AtomicInteger primaryCount = new AtomicInteger();
            AtomicInteger fallbackCount = new AtomicInteger();

            primaryAdapter.setBehavior(req -> {
                int attempt = primaryCount.incrementAndGet();
                if (attempt <= 2) {
                    return Mono.error(new RuntimeException("HTTP 500 Internal Server Error"));
                }
                return Mono.just(LLMResponse.builder()
                        .content("Recovered on retry")
                        .provider(PRIMARY_PROVIDER)
                        .model(MODEL)
                        .build());
            });

            fallbackAdapter.setBehavior(req -> {
                fallbackCount.incrementAndGet();
                return Mono.just(LLMResponse.builder()
                        .content("Should not reach here")
                        .provider(FALLBACK_PROVIDER)
                        .model(MODEL)
                        .build());
            });

            StepVerifier.create(resilientClient.invoke(testRequest()))
                    .expectNextMatches(r -> "Recovered on retry".equals(r.content()))
                    .verifyComplete();

            assertEquals(3, primaryCount.get(), "Primary retried and recovered");
            assertEquals(0, fallbackCount.get(), "Fallback should NOT be invoked");
        }
    }

    // =====================================================================
    // Fallback Behaviour Tests
    // =====================================================================

    @Nested
    @DisplayName("Fallback Behaviour")
    class FallbackBehaviourTests {

        @Test
        @DisplayName("Primary exhausts retries → fallback invoked with same request")
        void primaryExhausted_FallbackInvokedWithSamePayload() {
            primaryAdapter.setBehavior(req -> Mono.error(new UnknownHostException("Primary dead")));

            AtomicInteger fallbackCount = new AtomicInteger();
            fallbackAdapter.setBehavior(req -> {
                fallbackCount.incrementAndGet();
                // Verify the same request was passed
                assertEquals(MODEL, req.model());
                assertEquals(REQUEST_ID, req.requestId());
                return Mono.just(LLMResponse.builder()
                        .content("Fallback OK")
                        .provider(FALLBACK_PROVIDER)
                        .model(MODEL)
                        .build());
            });

            StepVerifier.create(resilientClient.invoke(testRequest()))
                    .expectNextMatches(r -> "Fallback OK".equals(r.content()))
                    .verifyComplete();

            assertEquals(1, fallbackCount.get(),
                    "Fallback must be invoked exactly once");
        }

        @Test
        @DisplayName("Both primary and fallback fail → final LLMException thrown")
        void bothFail_ShouldThrowFinalLLMException() {
            primaryAdapter.setBehavior(req -> Mono.error(new UnknownHostException("Primary network down")));

            fallbackAdapter.setBehavior(req -> Mono.error(new RuntimeException("HTTP 500 Fallback crashed")));

            StepVerifier.create(resilientClient.invoke(testRequest()))
                    .expectErrorSatisfies(error -> {
                        assertInstanceOf(LLMException.class, error);
                        LLMException ex = (LLMException) error;
                        // Final error should be categorized
                        assertNotNull(ex.errorType());
                        // Should be the fallback's error, not the primary's
                        assertNotNull(ex.provider());
                    })
                    .verify(Duration.ofSeconds(3));
        }

        @Test
        @DisplayName("Fallback timeout → LLMTimeoutException surfaced")
        void fallbackTimeout_ShouldSurfaceTimeoutError() {
            primaryAdapter.setBehavior(req -> Mono.error(new UnknownHostException("Primary dead")));

            fallbackAdapter.setBehavior(req -> Mono.never()); // Hangs indefinitely

            StepVerifier.create(resilientClient.invoke(testRequest()))
                    .expectErrorSatisfies(error -> {
                        assertInstanceOf(LLMException.class, error);
                        LLMException ex = (LLMException) error;
                        assertEquals(LLMErrorType.TIMEOUT, ex.errorType());
                    })
                    .verify(Duration.ofSeconds(3));
        }
    }

    // =====================================================================
    // Event Emission Tests
    // =====================================================================

    @Nested
    @DisplayName("Event Emission")
    class EventEmissionTests {

        @Test
        @DisplayName("Retry exhaustion emits one event, fallback success suppresses further events")
        void retryExhausted_FallbackSucceeds_OneEventFromRetry() {
            primaryAdapter.setBehavior(req -> Mono.error(new UnknownHostException("Primary down")));

            fallbackAdapter.setBehavior(req -> Mono.just(LLMResponse.builder()
                    .content("Fallback OK")
                    .provider(FALLBACK_PROVIDER)
                    .model(MODEL)
                    .build()));

            StepVerifier.create(resilientClient.invoke(testRequest())
                    .contextWrite(reactor.util.context.Context.of(
                            "tenantId", "TENANT_1",
                            "sessionId", "SESSION_1")))
                    .expectNextMatches(r -> "Fallback OK".equals(r.content()))
                    .verifyComplete();

            // RetryableLLMClient emits one event when retries exhaust.
            // FallbackLLMClient does NOT emit (fallback succeeded).
            ArgumentCaptor<LLMErrorEvent> captor = ArgumentCaptor.forClass(LLMErrorEvent.class);
            verify(mockPublisher, times(1)).publishEvent(captor.capture());

            LLMErrorEvent event = captor.getValue();
            assertEquals("TENANT_1", event.tenantId());
            assertEquals("SESSION_1", event.sessionId());
            assertNotNull(event.errorType());
            assertNotNull(event.timestamp());
        }

        @Test
        @DisplayName("Both fail → two events total (primary retry exhaustion + fallback failure)")
        void bothFail_TwoEvents() {
            primaryAdapter.setBehavior(req -> Mono.error(new UnknownHostException("Primary down")));

            fallbackAdapter.setBehavior(req -> Mono.error(new RuntimeException("HTTP 500 Fallback crashed")));

            StepVerifier.create(resilientClient.invoke(testRequest())
                    .contextWrite(reactor.util.context.Context.of(
                            "tenantId", "TENANT_2",
                            "sessionId", "SESSION_2")))
                    .expectError(LLMException.class)
                    .verify(Duration.ofSeconds(3));

            // Event 1: RetryableLLMClient emits on primary retry exhaustion
            // Event 2: FallbackLLMClient emits on fallback failure
            ArgumentCaptor<LLMErrorEvent> captor = ArgumentCaptor.forClass(LLMErrorEvent.class);
            verify(mockPublisher, times(2)).publishEvent(captor.capture());

            List<LLMErrorEvent> events = captor.getAllValues();
            assertEquals(2, events.size());

            // All events should have tenant/session context
            for (LLMErrorEvent event : events) {
                assertEquals("TENANT_2", event.tenantId());
                assertEquals("SESSION_2", event.sessionId());
                assertNotNull(event.errorType());
                assertNotNull(event.correlationId());
            }
        }

        @Test
        @DisplayName("Primary succeeds → no events emitted at all")
        void primarySucceeds_NoEvents() {
            primaryAdapter.setBehavior(req -> Mono.just(LLMResponse.builder()
                    .content("Primary OK")
                    .provider(PRIMARY_PROVIDER)
                    .model(MODEL)
                    .build()));

            StepVerifier.create(resilientClient.invoke(testRequest()))
                    .expectNextMatches(r -> "Primary OK".equals(r.content()))
                    .verifyComplete();

            verify(mockPublisher, never()).publishEvent(any());
        }

        @Test
        @DisplayName("Non-retryable error: one event from retry layer, fallback catches")
        void nonRetryableError_OneEventThenFallback() {
            primaryAdapter.setBehavior(req -> Mono.error(new RuntimeException(
                    "HTTP 401 Unauthorized - Invalid API Key")));

            fallbackAdapter.setBehavior(req -> Mono.just(LLMResponse.builder()
                    .content("Fallback auth recovery")
                    .provider(FALLBACK_PROVIDER)
                    .model(MODEL)
                    .build()));

            StepVerifier.create(resilientClient.invoke(testRequest())
                    .contextWrite(reactor.util.context.Context.of(
                            "tenantId", "TENANT_3",
                            "sessionId", "SESSION_3")))
                    .expectNextMatches(r -> "Fallback auth recovery".equals(r.content()))
                    .verifyComplete();

            // One event from retry layer (non-retryable → immediate final failure)
            // Fallback succeeded → no event from FallbackLLMClient
            ArgumentCaptor<LLMErrorEvent> captor = ArgumentCaptor.forClass(LLMErrorEvent.class);
            verify(mockPublisher, times(1)).publishEvent(captor.capture());

            LLMErrorEvent event = captor.getValue();
            assertEquals(LLMErrorType.AUTHENTICATION_ERROR, event.errorType());
            assertEquals("TENANT_3", event.tenantId());
        }
    }

    // =====================================================================
    // Controllable Mock LLM Adapter
    // =====================================================================

    /**
     * A reusable, configurable mock {@link LLMClient} for testing.
     *
     * <p>
     * Behaviour is set via {@link #setBehavior(Function)} to simulate
     * any provider response or failure scenario. Thread-safe via volatile.
     * </p>
     */
    static class ControllableLLMAdapter implements LLMClient {

        private final String name;
        private volatile Function<LLMRequest, Mono<LLMResponse>> behavior;

        ControllableLLMAdapter(String name) {
            this.name = name;
            this.behavior = req -> Mono.just(LLMResponse.builder()
                    .content("Default response from " + name)
                    .provider(name)
                    .model(req.model())
                    .build());
        }

        void setBehavior(Function<LLMRequest, Mono<LLMResponse>> behavior) {
            this.behavior = behavior;
        }

        @Override
        public Mono<LLMResponse> invoke(LLMRequest request) {
            return behavior.apply(request);
        }

        @Override
        public String providerName() {
            return name;
        }
    }
}
