package com.vnova.core.application;

import com.vnova.contracts.memory.MemorySnapshot;
import com.vnova.core.config.SessionProperties;
import com.vnova.core.memory.cleanup.SessionCleanupScheduler;
import com.vnova.core.memory.service.MemoryService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import reactor.test.StepVerifier;

import java.time.Duration;
import java.util.Collections;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Feature-level verification: Validates the entire "Session Memory" feature as
 * a whole.
 */
@SpringBootTest
@ActiveProfiles("test")
public class SessionMemoryFeatureTest {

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
    @DisplayName("Verify full Session Memory lifecycle: Isolation -> Mutability -> Selective Cleanup")
    public void testFullSessionMemoryFeatureLifecycle() throws InterruptedException {
        // --- PHASE 1: Initialization & Isolation ---
        String sessionA = "A-" + UUID.randomUUID();
        String sessionB = "B-" + UUID.randomUUID();

        memoryService.saveTurn(sessionA, "A-User-1", "A-Assistant-1").block();
        memoryService.saveTurn(sessionB, "B-User-1", "B-Assistant-1").block();

        memoryService.updateContext(sessionA, Map.of("owner", "Alice", "mode", "pro")).block();
        memoryService.updateContext(sessionB, Map.of("owner", "Bob", "mode", "trial")).block();

        // Verify Isolation
        MemorySnapshot snapA = memoryService.loadSnapshot(sessionA).block();
        MemorySnapshot snapB = memoryService.loadSnapshot(sessionB).block();

        assertNotNull(snapA);
        assertNotNull(snapB);
        assertEquals("Alice", snapA.contextMetadata().get("owner"));
        assertEquals("Bob", snapB.contextMetadata().get("owner"));

        // --- PHASE 2: Mutability ---
        memoryService.updateContext(sessionA, Map.of("mode", "enterprise", "newKey", "val1")).block();
        memoryService.updateContext(sessionB, Collections.singletonMap("mode", null)).block(); // Key deletion

        snapA = memoryService.loadSnapshot(sessionA).block();
        snapB = memoryService.loadSnapshot(sessionB).block();

        assertNotNull(snapA);
        assertNotNull(snapB);
        assertEquals("enterprise", snapA.contextMetadata().get("mode"));
        assertEquals("val1", snapA.contextMetadata().get("newKey"));
        assertNull(snapB.contextMetadata().get("mode"), "Mode should be cleared in Session B");
        assertEquals("Bob", snapB.contextMetadata().get("owner"), "Existing keys should persist in Session B");

        // --- PHASE 3: Selective Auto-Cleanup ---
        Duration originalTtl = sessionProperties.getTtl();
        try {
            sessionProperties.setTtl(Duration.ZERO);
            cleanupScheduler.cleanup();

            // Allow async cleanup to finish
            Thread.sleep(100);

            // Verify both are purged
            StepVerifier.create(memoryService.loadSnapshot(sessionA))
                    .assertNext(purgedA -> {
                        assertTrue(purgedA.recentTurns().isEmpty(), "Session A history should be purged");
                        assertTrue(purgedA.contextMetadata().isEmpty(), "Session A context should be purged");
                    })
                    .verifyComplete();

            StepVerifier.create(memoryService.loadSnapshot(sessionB))
                    .assertNext(purgedB -> {
                        assertTrue(purgedB.recentTurns().isEmpty(), "Session B history should be purged");
                        assertTrue(purgedB.contextMetadata().isEmpty(), "Session B context should be purged");
                    })
                    .verifyComplete();

        } finally {
            sessionProperties.setTtl(originalTtl);
        }
    }
}
