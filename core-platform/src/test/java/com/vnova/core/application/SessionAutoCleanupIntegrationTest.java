package com.vnova.core.application;

import com.vnova.contracts.memory.MemorySnapshot;
import com.vnova.core.config.SessionProperties;
import com.vnova.core.memory.cleanup.SessionCleanupScheduler;
import com.vnova.core.memory.service.MemoryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

import org.springframework.test.context.TestPropertySource;

@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = "spring.datasource.url=jdbc:h2:mem:cleanup_test;DB_CLOSE_DELAY=-1")
public class SessionAutoCleanupIntegrationTest {

    @Autowired
    private MemoryService memoryService;

    @MockBean
    private AiClient aiClient;

    @MockBean
    private ExecutionClient executionClient;

    @Autowired
    private SessionCleanupScheduler cleanupScheduler;

    @Autowired
    private SessionProperties sessionProperties;

    @Test
    public void testAutomaticCleanupLifecycle() throws InterruptedException {
        String sessionId = "expire-me-session-" + java.util.UUID.randomUUID();
        String tenantId = "test-tenant";

        // 1. Create session data
        memoryService.saveTurn(sessionId, "Hello", "Hi there", tenantId);
        memoryService.updateContext(sessionId, java.util.Map.of("key1", "val1"));

        // Verify it exists
        MemorySnapshot snapshot = memoryService.loadSnapshot(sessionId);
        assertNotNull(snapshot);
        assertEquals("val1", snapshot.contextMetadata().get("key1"));
        assertFalse(snapshot.recentTurns().isEmpty());

        // 2. Adjust TTL for testing (simulated inactivity)
        // Since we can't easily mock Instant.now() in the scheduler without refactoring
        // to a Clock,
        // we'll set the TTL to a negative value or zero to force expiration,
        // OR we wait if the duration is small.

        Duration originalTtl = sessionProperties.getTtl();
        try {
            // Force immediate expiration by setting TTL to 0
            sessionProperties.setTtl(Duration.ZERO);

            // 3. Trigger cleanup manually (since @Scheduled is async/periodic)
            cleanupScheduler.cleanup();

            // 4. Verify data is purged
            MemorySnapshot purgedSnapshot = memoryService.loadSnapshot(sessionId);

            // In our system, loadSnapshot returns a NEW snapshot if it doesn't exist
            // but recentTurns and contextMetadata should be empty.
            assertTrue(purgedSnapshot.recentTurns().isEmpty(), "Conversation history should be purged");
            assertTrue(purgedSnapshot.contextMetadata().isEmpty(), "Context metadata should be purged");

        } finally {
            sessionProperties.setTtl(originalTtl);
        }
    }
}
