package com.vnova.core.events;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link LoggingEventPublisher}.
 * Verifies that publish does not throw and completes without error.
 */
@ExtendWith(MockitoExtension.class)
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
}
