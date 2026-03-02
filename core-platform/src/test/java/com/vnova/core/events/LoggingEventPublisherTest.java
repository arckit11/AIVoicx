package com.vnova.core.events;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.vnova.core.memory.event.MemoryOperationEvent;
import com.vnova.core.memory.event.MemoryOperationOutcome;
import com.vnova.core.memory.event.MemoryOperationType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link LoggingEventPublisher}.
 */
class LoggingEventPublisherTest {

    private final LoggingEventPublisher publisher = new LoggingEventPublisher();

    @Test
    @DisplayName("publish should log SessionExpiredEvent without throwing")
    void publishShouldHandleSessionExpiredEvent() {
        SessionExpiredEvent event = new SessionExpiredEvent("s-1", "t-1", "corr-42");

        assertDoesNotThrow(() -> publisher.publish(event));
    }

    @Test
    @DisplayName("publish should handle null correlation ID without error")
    void publishShouldHandleNullCorrelationId() {
        SessionExpiredEvent event = new SessionExpiredEvent("s-2", "t-2", null);

        assertDoesNotThrow(() -> publisher.publish(event));
    }

    @Test
    @DisplayName("publish should log structured fields for memory operation events")
    void publishShouldLogStructuredMemoryFields() {
        Logger logger = (Logger) LoggerFactory.getLogger(LoggingEventPublisher.class);
        ListAppender<ILoggingEvent> listAppender = new ListAppender<>();
        listAppender.start();
        logger.addAppender(listAppender);

        try {
            MemoryOperationEvent event = new MemoryOperationEvent(
                    "tenant-1",
                    "session-1",
                    "corr-1",
                    MemoryOperationType.READ,
                    MemoryOperationOutcome.SUCCESS,
                    4,
                    null,
                    null);

            publisher.publish(event);

            assertFalse(listAppender.list.isEmpty(), "Expected at least one log entry");
            String message = listAppender.list.get(listAppender.list.size() - 1).getFormattedMessage();
            assertTrue(message.contains("\"operation\":\"READ\""));
            assertTrue(message.contains("\"outcome\":\"SUCCESS\""));
            assertTrue(message.contains("\"tenantId\":\"tenant-1\""));
            assertTrue(message.contains("\"sessionId\":\"session-1\""));
            assertTrue(message.contains("\"correlationId\":\"corr-1\""));
            assertTrue(message.contains("\"contextEntries\":4"));
        } finally {
            logger.detachAppender(listAppender);
        }
    }
}
