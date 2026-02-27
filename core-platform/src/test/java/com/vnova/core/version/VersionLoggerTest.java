package com.vnova.core.version;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class VersionLoggerTest {

    private final Logger logger = (Logger) LoggerFactory.getLogger(VersionLogger.class);
    private final ListAppender<ILoggingEvent> appender = new ListAppender<>();

    @AfterEach
    void tearDown() {
        logger.detachAppender(appender);
    }

    @Test
    void startupLogContainsVersionIdentity() {
        VersionService versionService = mock(VersionService.class);
        when(versionService.getVersionInfo()).thenReturn(new VersionInfo(
                "core-platform",
                "1.0.0",
                "1.0.0+9",
                "2026-02-26T08:00:00Z",
                "abc1234",
                "LOCAL",
                Instant.parse("2026-02-26T09:00:00Z")));

        appender.start();
        logger.addAppender(appender);

        VersionLogger versionLogger = new VersionLogger(versionService);
        versionLogger.logStartup("boot-1", 321L);

        assertTrue(appender.list.stream().anyMatch(event -> event.getFormattedMessage().contains("Version: 1.0.0")));
        assertTrue(appender.list.stream().anyMatch(event -> event.getFormattedMessage().contains("Commit: abc1234")));
    }
}
