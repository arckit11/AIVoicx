package com.vnova.core.application;

import com.vnova.contracts.memory.MemorySnapshot;
import com.vnova.core.memory.cleanup.SessionCleanupScheduler;
import com.vnova.core.memory.config.SessionMemoryProperties;
import com.vnova.core.memory.service.MemoryService;
import com.vnova.core.validation.RequestValidator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import com.vnova.core.application.AiClient;
import com.vnova.core.application.ExecutionClient;
import com.vnova.core.validation.RequestValidator;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.Collections;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Feature-level verification: validates the session memory lifecycle end-to-end.
 */
import org.springframework.test.context.TestPropertySource;

@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = "spring.datasource.url=jdbc:h2:mem:feature_test;DB_CLOSE_DELAY=-1")
public class SessionMemoryFeatureTest {

    @Autowired
    private MemoryService memoryService;

    @Autowired
    private SessionCleanupScheduler cleanupScheduler;

    @Autowired
    private SessionMemoryProperties sessionMemoryProperties;

    @MockBean
    private AiClient aiClient;

    @MockBean
    private ExecutionClient executionClient;

    @MockBean
    private RequestValidator requestValidator;

    @MockBean
    private RequestValidator requestValidator;

    @Test
    @DisplayName("Verify full Session Memory lifecycle: Isolation -> Mutability -> Selective Cleanup")
    public void testFullSessionMemoryFeatureLifecycle() throws InterruptedException {
        String sessionA = "A-" + UUID.randomUUID();
        String sessionB = "B-" + UUID.randomUUID();
        String tenantId = "feature-test-tenant";

        withTenant(tenantId, memoryService.saveTurn(sessionA, "A-User-1", "A-Assistant-1")).block();
        withTenant(tenantId, memoryService.saveTurn(sessionB, "B-User-1", "B-Assistant-1")).block();

        withTenant(tenantId, memoryService.updateContext(sessionA, Map.of("owner", "Alice", "mode", "pro"))).block();
        withTenant(tenantId, memoryService.updateContext(sessionB, Map.of("owner", "Bob", "mode", "trial"))).block();

        MemorySnapshot snapA = withTenant(tenantId, memoryService.loadSnapshot(sessionA)).block();
        MemorySnapshot snapB = withTenant(tenantId, memoryService.loadSnapshot(sessionB)).block();

        assertNotNull(snapA);
        assertNotNull(snapB);
        assertEquals("Alice", snapA.contextMetadata().get("owner"));
        assertEquals("Bob", snapB.contextMetadata().get("owner"));

        withTenant(tenantId, memoryService.updateContext(sessionA, Map.of("mode", "enterprise", "newKey", "val1"))).block();
        withTenant(tenantId, memoryService.updateContext(sessionB, Collections.singletonMap("mode", null))).block();

        snapA = withTenant(tenantId, memoryService.loadSnapshot(sessionA)).block();
        snapB = withTenant(tenantId, memoryService.loadSnapshot(sessionB)).block();

        assertNotNull(snapA);
        assertNotNull(snapB);
        assertEquals("enterprise", snapA.contextMetadata().get("mode"));
        assertEquals("val1", snapA.contextMetadata().get("newKey"));
        assertNull(snapB.contextMetadata().get("mode"), "Mode should be cleared in Session B");
        assertEquals("Bob", snapB.contextMetadata().get("owner"), "Existing keys should persist in Session B");

        int originalTtl = sessionMemoryProperties.getTtlMinutes();
        try {
            sessionMemoryProperties.setTtlMinutes(0);
            cleanupScheduler.cleanup();

            Thread.sleep(100);

            StepVerifier.create(withTenant(tenantId, memoryService.loadSnapshot(sessionA)))
                    .assertNext(purgedA -> {
                        assertTrue(purgedA.recentTurns().isEmpty(), "Session A history should be purged");
                        assertTrue(purgedA.contextMetadata().isEmpty(), "Session A context should be purged");
                    })
                    .verifyComplete();

            StepVerifier.create(withTenant(tenantId, memoryService.loadSnapshot(sessionB)))
                    .assertNext(purgedB -> {
                        assertTrue(purgedB.recentTurns().isEmpty(), "Session B history should be purged");
                        assertTrue(purgedB.contextMetadata().isEmpty(), "Session B context should be purged");
                    })
                    .verifyComplete();
        } finally {
            sessionMemoryProperties.setTtlMinutes(originalTtl);
        }
    }

    private <T> Mono<T> withTenant(String tenantId, Mono<T> publisher) {
        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(tenantId, null, java.util.List.of());
        return publisher.contextWrite(ReactiveSecurityContextHolder.withAuthentication(auth));
    }
}
