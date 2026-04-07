package com.vnova.ai.client;

import com.vnova.ai.config.LLMPerformanceProperties;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;
import java.util.Map;
import com.vnova.ai.metrics.LLMMetrics;
import static org.mockito.Mockito.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Validates the {@link LatencyAwareLLMClient} behavior, specifically ensuring
 * that MDC (Mapped Diagnostic Context) fields are correctly populated for
 * monitoring observability, and that the slow-response threshold is respected.
 */
class LatencyAwareLLMClientTest {

    private static final String PROVIDER = "test-provider";
    private static final String MODEL = "test-model";
    private static final String REQUEST_ID = "req-observability";

    private LLMRequest testRequest() {
        return LLMRequest.builder()
                .model(MODEL)
                .messages(List.of(new LLMRequest.Message("user", "Hello")))
                .requestId(REQUEST_ID)
                .build();
    }

    @Test
    @DisplayName("Fast response invokes DEBUG log with full MDC context")
    void fastResponse_LogsDebugWithMdc() throws InterruptedException {
        LLMPerformanceProperties props = new LLMPerformanceProperties();
        props.setSlowResponseThresholdMillis(5000L); // 5 sec threshold

        LLMClient mockDelegate = new LLMClient() {
            @Override
            public Mono<LLMResponse> invoke(LLMRequest request) {
                return Mono.just(LLMResponse.builder()
                        .content("Fast reply")
                        .provider(PROVIDER)
                        .model(MODEL)
                        .build());
            }

            @Override
            public String providerName() {
                return PROVIDER;
            }
        };

        LLMMetrics mockMetrics = mock(LLMMetrics.class);
        LatencyAwareLLMClient client = new LatencyAwareLLMClient(mockDelegate, props, mockMetrics);

        // Attach a ListAppender to capture logs
        Logger logger = (Logger) LoggerFactory.getLogger(LatencyAwareLLMClient.class);

        // Save original level and set to DEBUG
        ch.qos.logback.classic.Level originalLevel = logger.getLevel();
        logger.setLevel(ch.qos.logback.classic.Level.DEBUG);

        ListAppender<ILoggingEvent> listAppender = new ListAppender<>();
        listAppender.start();
        logger.addAppender(listAppender);

        try {
            StepVerifier.create(client.invoke(testRequest())
                    .contextWrite(ctx -> ctx.put("tenantId", "tenant-123")
                            .put("sessionId", "session-456")))
                    .expectNextMatches(resp -> "Fast reply".equals(resp.content()))
                    .verifyComplete();

            // Wait for async logging to complete
            Thread.sleep(100);

            // Verify logged event
            List<ILoggingEvent> logsList = listAppender.list;
            assertFalse(logsList.isEmpty(), "Expected log events to be captured");

            ILoggingEvent logEvent = logsList.get(logsList.size() - 1);
            assertEquals(ch.qos.logback.classic.Level.DEBUG, logEvent.getLevel());
            assertTrue(logEvent.getFormattedMessage().contains("LLM request completed"));

            Map<String, String> mdc = logEvent.getMDCPropertyMap();
            assertEquals(PROVIDER, mdc.get("provider"));
            assertEquals(MODEL, mdc.get("model"));
            assertEquals(REQUEST_ID, mdc.get("correlationId"));
            assertEquals("SUCCESS", mdc.get("outcome"));
            assertEquals("tenant-123", mdc.get("tenantId"));
            assertEquals("session-456", mdc.get("sessionId"));
            assertNotNull(mdc.get("latencyMillis"), "latencyMillis must be populated");

            verify(mockMetrics).recordRequest(PROVIDER, MODEL);
            verify(mockMetrics).recordSuccess(eq(PROVIDER), eq(MODEL), anyLong());
        } finally {
            logger.detachAppender(listAppender);
            logger.setLevel(originalLevel);
        }
    }

    @Test
    @DisplayName("Slow response invokes WARN log with full MDC context")
    void slowResponse_LogsWarnWithMdc() throws InterruptedException {
        LLMPerformanceProperties props = new LLMPerformanceProperties();
        props.setSlowResponseThresholdMillis(10L); // tiny threshold to guarantee slow response

        LLMClient mockDelegate = new LLMClient() {
            @Override
            public Mono<LLMResponse> invoke(LLMRequest request) {
                return Mono.defer(() -> {
                    try {
                        Thread.sleep(50); // Intentionally block here specifically for testing slow path safely
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                    return Mono.just(LLMResponse.builder()
                            .content("Slow reply")
                            .provider(PROVIDER)
                            .model(MODEL)
                            .build());
                });
            }

            @Override
            public String providerName() {
                return PROVIDER;
            }
        };

        LLMMetrics mockMetrics = mock(LLMMetrics.class);
        LatencyAwareLLMClient client = new LatencyAwareLLMClient(mockDelegate, props, mockMetrics);

        Logger logger = (Logger) LoggerFactory.getLogger(LatencyAwareLLMClient.class);
        ListAppender<ILoggingEvent> listAppender = new ListAppender<>();
        listAppender.start();
        logger.addAppender(listAppender);

        try {
            StepVerifier.create(client.invoke(testRequest())
                    .contextWrite(ctx -> ctx.put("tenantId", "tenant-slow")
                            .put("sessionId", "session-007")))
                    .expectNextMatches(resp -> "Slow reply".equals(resp.content()))
                    .verifyComplete();

            // Wait for async logging to complete
            Thread.sleep(100);

            List<ILoggingEvent> logsList = listAppender.list;
            assertFalse(logsList.isEmpty(), "Expected log events to be captured");

            ILoggingEvent logEvent = logsList.get(logsList.size() - 1);
            assertEquals(ch.qos.logback.classic.Level.WARN, logEvent.getLevel());
            assertTrue(logEvent.getMessage().contains("Slow LLM response detected"));

            Map<String, String> mdc = logEvent.getMDCPropertyMap();
            assertEquals(PROVIDER, mdc.get("provider"));
            assertEquals(MODEL, mdc.get("model"));
            assertEquals(REQUEST_ID, mdc.get("correlationId"));
            assertEquals("SUCCESS", mdc.get("outcome"));
            assertEquals("tenant-slow", mdc.get("tenantId"));
            assertEquals("session-007", mdc.get("sessionId"));

            long reportedLatency = Long.parseLong(mdc.get("latencyMillis"));
            assertTrue(reportedLatency > 10L, "Reported latency should exceed the 10ms threshold");

            verify(mockMetrics).recordRequest(PROVIDER, MODEL);
            verify(mockMetrics).recordSuccess(eq(PROVIDER), eq(MODEL), longThat(l -> l > 10L));
        } finally {
            logger.detachAppender(listAppender);
        }
    }

    @Test
    @DisplayName("Error response invokes WARN log and recordError metrics")
    void errorResponse_InvokesRecordError() {
        LLMPerformanceProperties props = new LLMPerformanceProperties();
        props.setSlowResponseThresholdMillis(5000L);

        LLMClient mockDelegate = new LLMClient() {
            @Override
            public Mono<LLMResponse> invoke(LLMRequest request) {
                return Mono.error(new RuntimeException("API failure simulated"));
            }

            @Override
            public String providerName() {
                return PROVIDER;
            }
        };

        LLMMetrics mockMetrics = mock(LLMMetrics.class);
        LatencyAwareLLMClient client = new LatencyAwareLLMClient(mockDelegate, props, mockMetrics);

        StepVerifier.create(client.invoke(testRequest()))
                .expectErrorMatches(throwable -> throwable instanceof RuntimeException &&
                        throwable.getMessage().equals("API failure simulated"))
                .verify();

        verify(mockMetrics).recordRequest(PROVIDER, MODEL);
        verify(mockMetrics).recordError(eq(PROVIDER), eq(MODEL), anyLong());
    }
}
