package com.vnova.ai.client;

import com.vnova.ai.error.LLMErrorType;
import com.vnova.ai.error.LLMException;
import com.vnova.ai.event.LLMErrorEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link FallbackLLMClient}.
 *
 * <p>
 * Validates that:
 * <ul>
 * <li>Fallback is invoked exactly once when primary fails.</li>
 * <li>Fallback is NOT invoked when primary succeeds.</li>
 * <li>Fallback error is surfaced if fallback also fails.</li>
 * <li>No fallback loops occur.</li>
 * <li>Event emission only on final failure.</li>
 * </ul>
 */
@SuppressWarnings("null")
class FallbackLLMClientTest {

    private static final String PRIMARY_PROVIDER = "primary-openai";
    private static final String FALLBACK_PROVIDER = "fallback-anthropic";
    private static final String MODEL = "gpt-4o";
    private static final String REQUEST_ID = "req-fallback-001";

    private LLMRequest testRequest() {
        return LLMRequest.builder()
                .model(MODEL)
                .messages(List.of(new LLMRequest.Message("user", "Hello")))
                .requestId(REQUEST_ID)
                .build();
    }

    // ─────────────────────────────────────────────────────────────
    // 1. Primary succeeds → fallback NOT invoked
    // ─────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Primary success → fallback is not invoked")
    void primarySuccess_ShouldNotInvokeFallback() {
        AtomicBoolean fallbackInvoked = new AtomicBoolean(false);

        LLMClient primary = stubClient(PRIMARY_PROVIDER,
                Mono.just(LLMResponse.builder()
                        .content("Primary responded")
                        .provider(PRIMARY_PROVIDER)
                        .model(MODEL)
                        .build()));

        LLMClient fallback = stubClient(FALLBACK_PROVIDER, Mono.defer(() -> {
            fallbackInvoked.set(true);
            return Mono.just(LLMResponse.builder()
                    .content("Fallback responded")
                    .provider(FALLBACK_PROVIDER)
                    .model(MODEL)
                    .build());
        }));

        FallbackLLMClient client = new FallbackLLMClient(primary, fallback, FALLBACK_PROVIDER);

        StepVerifier.create(client.invoke(testRequest()))
                .expectNextMatches(r -> "Primary responded".equals(r.content()))
                .verifyComplete();

        assertFalse(fallbackInvoked.get(), "Fallback should not be invoked when primary succeeds");
    }

    // ─────────────────────────────────────────────────────────────
    // 2. Primary fails → fallback invoked exactly once
    // ─────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Primary fails → fallback activated and responds")
    void primaryFails_ShouldActivateFallback() {
        LLMClient primary = stubClient(PRIMARY_PROVIDER,
                Mono.error(new LLMException(
                        LLMErrorType.PROVIDER_ERROR,
                        PRIMARY_PROVIDER, MODEL, REQUEST_ID,
                        "Primary crashed", null)));

        LLMClient fallback = stubClient(FALLBACK_PROVIDER,
                Mono.just(LLMResponse.builder()
                        .content("Fallback saved the day")
                        .provider(FALLBACK_PROVIDER)
                        .model(MODEL)
                        .build()));

        FallbackLLMClient client = new FallbackLLMClient(primary, fallback, FALLBACK_PROVIDER);

        StepVerifier.create(client.invoke(testRequest()))
                .expectNextMatches(r -> "Fallback saved the day".equals(r.content()))
                .verifyComplete();
    }

    // ─────────────────────────────────────────────────────────────
    // 3. Both fail → fallback error surfaced
    // ─────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Both providers fail → fallback error is surfaced")
    void bothFail_ShouldSurfaceFallbackError() {
        LLMClient primary = stubClient(PRIMARY_PROVIDER,
                Mono.error(new LLMException(
                        LLMErrorType.NETWORK_ERROR,
                        PRIMARY_PROVIDER, MODEL, REQUEST_ID,
                        "Primary network down", null)));

        LLMClient fallback = stubClient(FALLBACK_PROVIDER,
                Mono.error(new LLMException(
                        LLMErrorType.RATE_LIMIT,
                        FALLBACK_PROVIDER, MODEL, REQUEST_ID,
                        "Fallback rate limited", null)));

        FallbackLLMClient client = new FallbackLLMClient(primary, fallback, FALLBACK_PROVIDER);

        StepVerifier.create(client.invoke(testRequest()))
                .expectErrorSatisfies(error -> {
                    assertInstanceOf(LLMException.class, error);
                    LLMException ex = (LLMException) error;
                    // The fallback's error should be the one surfaced
                    assertEquals(LLMErrorType.RATE_LIMIT, ex.errorType());
                    assertEquals(FALLBACK_PROVIDER, ex.provider());
                })
                .verify(Duration.ofSeconds(2));
    }

    // ─────────────────────────────────────────────────────────────
    // 4. Fallback invoked exactly once (no loops)
    // ─────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Fallback invoked exactly once — no loops")
    void fallback_ShouldBeInvokedExactlyOnce() {
        AtomicInteger fallbackCount = new AtomicInteger(0);

        LLMClient primary = stubClient(PRIMARY_PROVIDER,
                Mono.error(new LLMException(
                        LLMErrorType.TIMEOUT,
                        PRIMARY_PROVIDER, MODEL, REQUEST_ID,
                        "Timed out", null)));

        LLMClient fallback = stubClient(FALLBACK_PROVIDER, Mono.defer(() -> {
            fallbackCount.incrementAndGet();
            return Mono.just(LLMResponse.builder()
                    .content("Fallback OK")
                    .provider(FALLBACK_PROVIDER)
                    .model(MODEL)
                    .build());
        }));

        FallbackLLMClient client = new FallbackLLMClient(primary, fallback, FALLBACK_PROVIDER);

        StepVerifier.create(client.invoke(testRequest()))
                .expectNextMatches(r -> "Fallback OK".equals(r.content()))
                .verifyComplete();

        assertEquals(1, fallbackCount.get(), "Fallback must be invoked exactly once");
    }

    // ─────────────────────────────────────────────────────────────
    // 5. Provider name includes fallback info
    // ─────────────────────────────────────────────────────────────

    @Test
    @DisplayName("providerName includes primary and fallback identifiers")
    void providerName_ShouldIncludeBothProviders() {
        LLMClient primary = stubClient(PRIMARY_PROVIDER, Mono.empty());
        LLMClient fallback = stubClient(FALLBACK_PROVIDER, Mono.empty());

        FallbackLLMClient client = new FallbackLLMClient(primary, fallback, FALLBACK_PROVIDER);

        String name = client.providerName();
        assertTrue(name.contains(PRIMARY_PROVIDER));
        assertTrue(name.contains(FALLBACK_PROVIDER));
    }

    // ─────────────────────────────────────────────────────────────
    // 6. Event emission: both fail → one event for fallback failure
    // ─────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Both fail → exactly one LLMErrorEvent emitted for fallback failure")
    void bothFail_ShouldEmitOneEventForFallbackFailure() {
        ApplicationEventPublisher mockPublisher = mock(ApplicationEventPublisher.class);

        LLMClient primary = stubClient(PRIMARY_PROVIDER,
                Mono.error(new LLMException(
                        LLMErrorType.NETWORK_ERROR,
                        PRIMARY_PROVIDER, MODEL, REQUEST_ID,
                        "Primary network down", null)));

        LLMClient fallback = stubClient(FALLBACK_PROVIDER,
                Mono.error(new LLMException(
                        LLMErrorType.PROVIDER_ERROR,
                        FALLBACK_PROVIDER, MODEL, REQUEST_ID,
                        "Fallback crashed", null)));

        FallbackLLMClient client = new FallbackLLMClient(
                primary, fallback, FALLBACK_PROVIDER, mockPublisher);

        StepVerifier.create(client.invoke(testRequest()))
                .expectError(LLMException.class)
                .verify(Duration.ofSeconds(2));

        // Verify exactly one event was emitted
        ArgumentCaptor<LLMErrorEvent> captor = ArgumentCaptor.forClass(LLMErrorEvent.class);
        verify(mockPublisher, times(1)).publishEvent(captor.capture());

        LLMErrorEvent event = captor.getValue();
        assertEquals(FALLBACK_PROVIDER, event.provider());
        assertEquals(LLMErrorType.PROVIDER_ERROR, event.errorType());
        assertTrue(event.errorMessage().contains("Fallback crashed"));
    }

    // ─────────────────────────────────────────────────────────────
    // 7. Fallback succeeds → no event from FallbackLLMClient
    // ─────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Fallback succeeds → no event emitted by FallbackLLMClient")
    void fallbackSucceeds_ShouldNotEmitEvent() {
        ApplicationEventPublisher mockPublisher = mock(ApplicationEventPublisher.class);

        LLMClient primary = stubClient(PRIMARY_PROVIDER,
                Mono.error(new LLMException(
                        LLMErrorType.TIMEOUT,
                        PRIMARY_PROVIDER, MODEL, REQUEST_ID,
                        "Primary timed out", null)));

        LLMClient fallback = stubClient(FALLBACK_PROVIDER,
                Mono.just(LLMResponse.builder()
                        .content("Fallback response")
                        .provider(FALLBACK_PROVIDER)
                        .model(MODEL)
                        .build()));

        FallbackLLMClient client = new FallbackLLMClient(
                primary, fallback, FALLBACK_PROVIDER, mockPublisher);

        StepVerifier.create(client.invoke(testRequest()))
                .expectNextMatches(r -> "Fallback response".equals(r.content()))
                .verifyComplete();

        // No event should be emitted — fallback succeeded
        verify(mockPublisher, never()).publishEvent(any());
    }

    // ─────────────────────────────────────────────────────────────
    // Helpers
    // ─────────────────────────────────────────────────────────────

    private static LLMClient stubClient(String providerName, Mono<LLMResponse> response) {
        return new LLMClient() {
            @Override
            public Mono<LLMResponse> invoke(LLMRequest request) {
                return response;
            }

            @Override
            public String providerName() {
                return providerName;
            }
        };
    }
}
