package com.vnova.ai.llm.observability.events;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.vnova.ai.llm.api.LlmRequest;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;

class LlmTraceEmitterTest {

    @Test
    void publishFailureDoesNotBreakCallerAndRedactsSecretsInLogs() {
        LlmTraceEventPublisher publisher = mock(LlmTraceEventPublisher.class);
        doThrow(new IllegalStateException("publisher failed Authorization=Bearer tok-123 api_key=123456"))
                .when(publisher).publish(any());

        LlmTraceEmitter emitter = new LlmTraceEmitter(
                new LlmTraceEventFactory(Clock.fixed(Instant.parse("2026-03-10T10:00:00Z"), ZoneOffset.UTC)),
                publisher
        );

        Logger logger = (Logger) LoggerFactory.getLogger(LlmTraceEmitter.class);
        ListAppender<ILoggingEvent> listAppender = new ListAppender<>();
        listAppender.start();
        logger.addAppender(listAppender);

        LlmRequest request = new LlmRequest(
                "tenant-1",
                "session-1",
                "request-1",
                "intent_detection",
                "gemini-2.5-flash",
                "prompt",
                Map.of("endpoint", "/ai/intent")
        );

        try {
            assertThatCode(() -> emitter.emit(
                    LlmTraceStage.LLM_REQUEST_RECEIVED,
                    LlmTraceStatus.STARTED,
                    "corr-1",
                    request,
                    "gemini",
                    "gemini-2.5-flash",
                    null,
                    null,
                    null,
                    null,
                    false
            )).doesNotThrowAnyException();

            assertThat(listAppender.list).hasSize(1);
            String logged = listAppender.list.get(0).getFormattedMessage();
            assertThat(logged).contains("LLM_TRACE_PUBLISH_FAILURE");
            assertThat(logged).doesNotContain("tok-123");
            assertThat(logged).doesNotContain("123456");
            assertThat(logged).contains("[REDACTED]");
        } finally {
            logger.detachAppender(listAppender);
            listAppender.stop();
        }
    }
}
