package com.vnova.ai.llm.observability.logging;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class LlmSafeLoggerTest {

    @Test
    void errorLogRedactsSecretsAndNeverLogsRawPromptOrResponse() {
        Logger logger = (Logger) LoggerFactory.getLogger(LlmSafeLogger.class);
        ListAppender<ILoggingEvent> listAppender = new ListAppender<>();
        listAppender.start();
        logger.addAppender(listAppender);

        try {
            LlmSafeLogger safeLogger = new LlmSafeLogger(new ObjectMapper());
            LlmLogMetadata metadata = new LlmLogMetadata(
                    "LLM_PROVIDER_CALL_FAILED",
                    "tenant-1",
                    "session-1",
                    "request-1",
                    "corr-1",
                    "gemini",
                    "gemini-2.5-flash",
                    "intent_detection",
                    "/ai/intent",
                    10,
                    12,
                    100L,
                    1,
                    1,
                    2,
                    false,
                    0,
                    "ALLOW",
                    "prompt-hash",
                    "response-hash",
                    "FAILED",
                    "IllegalStateException",
                    Instant.parse("2026-03-10T10:00:00Z")
            );

            Throwable error = new IllegalStateException(
                    "Authorization: Bearer token123 api_key=abc123456 password=secret"
            );
            safeLogger.error(metadata, error);

            assertThat(listAppender.list).hasSize(1);
            String logged = listAppender.list.get(0).getFormattedMessage();
            assertThat(logged).contains("LLM_OBSERVABILITY");
            assertThat(logged).doesNotContain("token123");
            assertThat(logged).doesNotContain("abc123456");
            assertThat(logged).doesNotContain("password=secret");
            assertThat(logged).contains("[REDACTED]");
            assertThat(logged).doesNotContain("raw prompt");
            assertThat(logged).doesNotContain("raw response");
        } finally {
            logger.detachAppender(listAppender);
            listAppender.stop();
        }
    }
}
