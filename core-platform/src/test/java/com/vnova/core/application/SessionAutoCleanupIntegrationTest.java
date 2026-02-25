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
import reactor.test.StepVerifier;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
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
        memoryService.saveTurn(sessionId, "Hello", "Hi there", tenantId).block();
        memoryService.updateContext(sessionId, java.util.Map.of("key1", "val1")).block();

        // Verify it exists
        MemorySnapshot snapshot = memoryService.loadSnapshot(sessionId).block();
        assertNotNull(snapshot);
        assertEquals("val1", snapshot.contextMetadata().get("key1"));
        assertFalse(snapshot.recentTurns().isEmpty());

        Duration originalTtl = sessionProperties.getTtl();
        try {
            // Force immediate expiration by setting TTL to 0
            sessionProperties.setTtl(Duration.ZERO);

            // 3. Trigger cleanup manually
            cleanupScheduler.cleanup();

            // Wait a bit for the async cleanup to complete
            Thread.sleep(100);

            // 4. Verify data is purged
            StepVerifier.create(memoryService.loadSnapshot(sessionId))
                    .assertNext(purgedSnapshot -> {
                        assertTrue(purgedSnapshot.recentTurns().isEmpty(), "Conversation history should be purged");
                        assertTrue(purgedSnapshot.contextMetadata().isEmpty(), "Context metadata should be purged");
                    })
                    .verifyComplete();

        } finally {
            sessionProperties.setTtl(originalTtl);
        }
    }
}
