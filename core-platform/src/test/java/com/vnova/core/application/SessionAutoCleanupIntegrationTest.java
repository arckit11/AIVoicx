package com.vnova.core.application;

import com.vnova.contracts.memory.MemorySnapshot;
import com.vnova.core.memory.config.SessionMemoryProperties;
import com.vnova.core.memory.cleanup.SessionCleanupScheduler;
import com.vnova.core.memory.service.MemoryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import reactor.test.StepVerifier;
import reactor.core.publisher.Mono;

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
    private SessionMemoryProperties sessionMemoryProperties;

    @Test
    public void testAutomaticCleanupLifecycle() throws InterruptedException {
        String sessionId = "expire-me-session-" + java.util.UUID.randomUUID();
        String tenantId = "test-tenant";

        // 1. Create session data
        withTenant(tenantId, memoryService.saveTurn(sessionId, "Hello", "Hi there")).block();
        memoryService.updateContext(sessionId, java.util.Map.of("key1", "val1")).block();

        // Verify it exists
        MemorySnapshot snapshot = memoryService.loadSnapshot(sessionId).block();
        assertNotNull(snapshot);
        assertEquals("val1", snapshot.contextMetadata().get("key1"));
        assertFalse(snapshot.recentTurns().isEmpty());

        int originalTtl = sessionMemoryProperties.getTtlMinutes();
        try {
            // Force immediate expiration by setting TTL to minimum
            sessionMemoryProperties.setTtlMinutes(0);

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
            sessionMemoryProperties.setTtlMinutes(originalTtl);
        }
    }

    private <T> Mono<T> withTenant(String tenantId, Mono<T> publisher) {
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                tenantId, null, java.util.List.of());
        return publisher.contextWrite(ReactiveSecurityContextHolder.withAuthentication(auth));
    }
}
