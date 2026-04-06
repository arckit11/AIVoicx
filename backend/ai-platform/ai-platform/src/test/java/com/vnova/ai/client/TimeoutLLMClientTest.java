package com.vnova.ai.client;

import com.vnova.ai.error.LLMErrorType;
import com.vnova.ai.error.LLMException;
import com.vnova.ai.error.LLMTimeoutException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Validates timeout protection across the LLM client stack.
 *
 * <p>
 * Covers all requirements:
 * <ol>
 * <li>Configurable timeout fires correctly.</li>
 * <li>Hanging requests are cancelled (no blocked threads).</li>
 * <li>Timeout produces {@link LLMTimeoutException} with full metadata.</li>
 * <li>Platform continues processing after timeout.</li>
 * <li>Timeout integrates correctly with retry (retryable TIMEOUT).</li>
 * <li>Non-timeout errors are unaffected.</li>
 * </ol>
 */
class TimeoutLLMClientTest {

    private static final Duration SHORT_TIMEOUT = Duration.ofMillis(100);
    private static final String PROVIDER = "test-provider";
    private static final String MODEL = "test-model";
    private static final String REQUEST_ID = "req-001";

    private static LLMRequest testRequest() {
        return LLMRequest.builder()
                .model(MODEL)
                .messages(List.of(new LLMRequest.Message("user", "Hello")))
                .requestId(REQUEST_ID)
                .build();
    }

    // ─────────────────────────────────────────────────────────────
    // 1. Timeout fires correctly
    // ─────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("1. Timeout enforcement")
    class TimeoutEnforcement {

        @Test
        @DisplayName("Request exceeding timeout throws LLMTimeoutException")
        void shouldThrowTimeoutWhenRequestExceedsLimit() {
            // Simulate a hanging provider with a named provider
            LLMClient hanging = new LLMClient() {
                @Override
                public Mono<LLMResponse> invoke(LLMRequest request) {
                    return Mono.never();
                }

                @Override
                public String providerName() {
                    return PROVIDER;
                }
            };

            TimeoutLLMClient timeoutClient = new TimeoutLLMClient(hanging, SHORT_TIMEOUT);

            StepVerifier.create(timeoutClient.invoke(testRequest()))
                    .expectErrorSatisfies(error -> {
                        assertInstanceOf(LLMTimeoutException.class, error);
                        LLMTimeoutException tex = (LLMTimeoutException) error;
                        assertEquals(LLMErrorType.TIMEOUT, tex.errorType());
                        assertEquals(PROVIDER, tex.provider());
                        assertEquals(MODEL, tex.model());
                        assertEquals(REQUEST_ID, tex.requestId());
                        assertEquals(SHORT_TIMEOUT.toMillis(), tex.configuredTimeoutMs());
                        assertTrue(tex.isRetryable(), "Timeout should be retryable");
                    })
                    .verify(Duration.ofSeconds(2));
        }

        @Test
        @DisplayName("Fast response completes before timeout")
        void shouldSucceedWhenResponseIsWithinTimeout() {
            LLMClient fast = request -> Mono.just(
                    LLMResponse.builder()
                            .content("Hello!")
                            .provider(PROVIDER)
                            .model(MODEL)
                            .build());

            TimeoutLLMClient timeoutClient = new TimeoutLLMClient(fast, SHORT_TIMEOUT);

            StepVerifier.create(timeoutClient.invoke(testRequest()))
                    .expectNextMatches(resp -> "Hello!".equals(resp.content()))
                    .verifyComplete();
        }
    }

    // ─────────────────────────────────────────────────────────────
    // 2. Request cancellation
    // ─────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("2. Request cancellation on timeout")
    class RequestCancellation {

        @Test
        @DisplayName("Pending request is cancelled when timeout fires — no threads blocked")
        void shouldCancelPendingRequestOnTimeout() {
            AtomicBoolean cancelled = new AtomicBoolean(false);

            LLMClient hanging = request -> Mono.<LLMResponse>never()
                    .doOnCancel(() -> cancelled.set(true));

            TimeoutLLMClient timeoutClient = new TimeoutLLMClient(hanging, SHORT_TIMEOUT);

            StepVerifier.create(timeoutClient.invoke(testRequest()))
                    .expectError(LLMTimeoutException.class)
                    .verify(Duration.ofSeconds(2));

            assertTrue(cancelled.get(),
                    "Pending request must be cancelled when timeout fires");
        }
    }

    // ─────────────────────────────────────────────────────────────
    // 3. Metadata validation
    // ─────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("3. Timeout exception metadata")
    class TimeoutMetadata {

        @Test
        @DisplayName("LLMTimeoutException carries all required metadata")
        void shouldCarryFullMetadata() {
            LLMTimeoutException ex = LLMTimeoutException.of(
                    "openai", "gpt-4o", "req-42",
                    Duration.ofMillis(5000), null);

            assertAll("Timeout exception metadata",
                    () -> assertEquals(LLMErrorType.TIMEOUT, ex.errorType()),
                    () -> assertEquals("openai", ex.provider()),
                    () -> assertEquals("gpt-4o", ex.model()),
                    () -> assertEquals("req-42", ex.requestId()),
                    () -> assertEquals(5000L, ex.configuredTimeoutMs()),
                    () -> assertEquals(504, ex.httpStatus()),
                    () -> assertTrue(ex.isRetryable()),
                    () -> assertNotNull(ex.timestamp()),
                    () -> assertTrue(ex.getMessage().contains("5000"),
                            "Message should contain timeout duration"));
        }
    }

    // ─────────────────────────────────────────────────────────────
    // 4. Platform continues after timeout
    // ─────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("4. Platform resilience after timeout")
    class PlatformResilience {

        @Test
        @DisplayName("Subsequent requests succeed after a timeout failure")
        void shouldContinueProcessingAfterTimeout() {
            AtomicInteger callCount = new AtomicInteger(0);

            LLMClient provider = request -> {
                int call = callCount.incrementAndGet();
                if (call == 1) {
                    // First call hangs
                    return Mono.never();
                }
                // Subsequent calls succeed
                return Mono.just(LLMResponse.builder()
                        .content("Response " + call)
                        .provider(PROVIDER)
                        .model(MODEL)
                        .build());
            };

            TimeoutLLMClient timeoutClient = new TimeoutLLMClient(provider, SHORT_TIMEOUT);

            // First call — should timeout
            StepVerifier.create(timeoutClient.invoke(testRequest()))
                    .expectError(LLMTimeoutException.class)
                    .verify(Duration.ofSeconds(2));

            // Second call — should succeed
            StepVerifier.create(timeoutClient.invoke(testRequest()))
                    .expectNextMatches(resp -> "Response 2".equals(resp.content()))
                    .verifyComplete();
        }
    }

    // ─────────────────────────────────────────────────────────────
    // 5. Timeout + SafeLLMClient integration
    // ─────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("5. Integration with SafeLLMClient")
    class SafeClientIntegration {

        @Test
        @DisplayName("Timeout flows through SafeLLMClient as LLMTimeoutException")
        void shouldPreserveTimeoutExceptionThroughSafeClient() {
            LLMClient hanging = request -> Mono.<LLMResponse>never();

            TimeoutLLMClient timeout = new TimeoutLLMClient(hanging, SHORT_TIMEOUT);
            SafeLLMClient safe = new SafeLLMClient(timeout);

            StepVerifier.create(safe.invoke(testRequest()))
                    .expectErrorSatisfies(error -> {
                        // TimeoutLLMClient emits LLMTimeoutException directly,
                        // SafeLLMClient should pass it through (it's already an LLMException)
                        assertInstanceOf(LLMException.class, error);
                        LLMException llmEx = (LLMException) error;
                        assertEquals(LLMErrorType.TIMEOUT, llmEx.errorType());
                        assertTrue(llmEx.isRetryable());
                    })
                    .verify(Duration.ofSeconds(2));
        }
    }

    // ─────────────────────────────────────────────────────────────
    // 6. Non-timeout errors unaffected
    // ─────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("6. Non-timeout errors pass through unchanged")
    class NonTimeoutErrors {

        @Test
        @DisplayName("Non-timeout error is not wrapped as timeout")
        void shouldNotConvertNonTimeoutErrors() {
            LLMClient failing = request -> Mono.error(
                    new RuntimeException("Provider unavailable"));

            TimeoutLLMClient timeoutClient = new TimeoutLLMClient(failing, SHORT_TIMEOUT);

            StepVerifier.create(timeoutClient.invoke(testRequest()))
                    .expectErrorSatisfies(error -> {
                        // Should remain a RuntimeException, not converted to timeout
                        assertInstanceOf(RuntimeException.class, error);
                        assertFalse(error instanceof LLMTimeoutException,
                                "Non-timeout errors must not be wrapped as LLMTimeoutException");
                    })
                    .verify(Duration.ofSeconds(2));
        }
    }

    // ─────────────────────────────────────────────────────────────
    // 7. Configuration validation
    // ─────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("7. Configuration validation")
    class ConfigValidation {

        @Test
        @DisplayName("Zero timeout is rejected")
        void shouldRejectZeroTimeout() {
            LLMClient client = request -> Mono.empty();
            assertThrows(IllegalArgumentException.class,
                    () -> new TimeoutLLMClient(client, Duration.ZERO));
        }

        @Test
        @DisplayName("Negative timeout is rejected")
        void shouldRejectNegativeTimeout() {
            LLMClient client = request -> Mono.empty();
            assertThrows(IllegalArgumentException.class,
                    () -> new TimeoutLLMClient(client, Duration.ofMillis(-1)));
        }

        @Test
        @DisplayName("Null delegate is rejected")
        void shouldRejectNullDelegate() {
            assertThrows(NullPointerException.class,
                    () -> new TimeoutLLMClient(null, Duration.ofSeconds(5)));
        }

        @Test
        @DisplayName("Null timeout is rejected")
        void shouldRejectNullTimeout() {
            LLMClient client = request -> Mono.empty();
            assertThrows(NullPointerException.class,
                    () -> new TimeoutLLMClient(client, null));
        }

        @Test
        @DisplayName("Timeout applies across different adapter implementations")
        void shouldWorkWithDifferentAdapters() {
            // Adapter A — hangs
            LLMClient adapterA = new LLMClient() {
                @Override
                public Mono<LLMResponse> invoke(LLMRequest request) {
                    return Mono.never();
                }

                @Override
                public String providerName() {
                    return "adapter-a";
                }
            };

            // Adapter B — hangs
            LLMClient adapterB = new LLMClient() {
                @Override
                public Mono<LLMResponse> invoke(LLMRequest request) {
                    return Mono.never();
                }

                @Override
                public String providerName() {
                    return "adapter-b";
                }
            };

            TimeoutLLMClient timeoutA = new TimeoutLLMClient(adapterA, SHORT_TIMEOUT);
            TimeoutLLMClient timeoutB = new TimeoutLLMClient(adapterB, SHORT_TIMEOUT);

            StepVerifier.create(timeoutA.invoke(testRequest()))
                    .expectErrorSatisfies(e -> {
                        LLMTimeoutException tex = (LLMTimeoutException) e;
                        assertEquals("adapter-a", tex.provider());
                    })
                    .verify(Duration.ofSeconds(2));

            StepVerifier.create(timeoutB.invoke(testRequest()))
                    .expectErrorSatisfies(e -> {
                        LLMTimeoutException tex = (LLMTimeoutException) e;
                        assertEquals("adapter-b", tex.provider());
                    })
                    .verify(Duration.ofSeconds(2));
        }
    }

    // ─────────────────────────────────────────────────────────────
    // 8. High concurrency safety
    // ─────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("8. Thread safety under concurrency")
    class ConcurrencySafety {

        @Test
        @DisplayName("Multiple concurrent timeout requests are handled safely")
        void shouldHandleConcurrentTimeouts() {
            LLMClient hanging = request -> Mono.<LLMResponse>never();
            TimeoutLLMClient timeoutClient = new TimeoutLLMClient(hanging, SHORT_TIMEOUT);

            // Fire 10 concurrent requests, all should timeout independently
            var results = Mono.zip(
                    timeoutClient.invoke(testRequest()).onErrorResume(e -> Mono.empty()),
                    timeoutClient.invoke(testRequest()).onErrorResume(e -> Mono.empty()),
                    timeoutClient.invoke(testRequest()).onErrorResume(e -> Mono.empty()),
                    timeoutClient.invoke(testRequest()).onErrorResume(e -> Mono.empty()),
                    timeoutClient.invoke(testRequest()).onErrorResume(e -> Mono.empty()));

            StepVerifier.create(results)
                    // All 5 error out and are swallowed → zip emits nothing
                    .verifyComplete();
        }
    }
}
