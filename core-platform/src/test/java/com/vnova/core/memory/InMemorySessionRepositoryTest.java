package com.vnova.core.memory;

import com.vnova.core.memory.entity.SessionEntity;
import com.vnova.core.memory.repository.InMemorySessionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import reactor.test.StepVerifier;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for InMemorySessionRepository (Reactive).
 */
class InMemorySessionRepositoryTest {

    private InMemorySessionRepository repository;

    @BeforeEach
    void setUp() {
        repository = new InMemorySessionRepository();
    }

    @Test
    void shouldSaveAndFindSession() {
        SessionEntity session = new SessionEntity();
        session.setSessionId("s1");
        session.setTenantId("t1");
        repository.save(session).block();

        StepVerifier.create(repository.findBySessionId("s1"))
                .assertNext(found -> {
                    assertEquals("s1", found.getSessionId());
                    assertEquals("t1", found.getTenantId());
                })
                .verifyComplete();
    }

    @Test
    void shouldReturnEmptyForUnknownSession() {
        StepVerifier.create(repository.findBySessionId("unknown"))
                .verifyComplete();
    }

    @Test
    void shouldIdentifyExpiredSessions() {
        Instant now = Instant.now();

        SessionEntity old = new SessionEntity();
        old.setSessionId("old");
        old.setTenantId("tenant-1");
        old.setLastActiveAt(now.minus(10, ChronoUnit.MINUTES));
        repository.save(old).block();

        SessionEntity recent = new SessionEntity();
        recent.setSessionId("recent");
        recent.setTenantId("tenant-1");
        recent.setLastActiveAt(now.minus(1, ChronoUnit.MINUTES));
        repository.save(recent).block();

        Instant threshold = now.minus(5, ChronoUnit.MINUTES);

        StepVerifier.create(repository.findExpiredSessionIdsByTenantId("tenant-1", threshold).collectList())
                .assertNext(ids -> {
                    assertEquals(1, ids.size());
                    assertTrue(ids.contains("old"));
                    assertFalse(ids.contains("recent"));
                })
                .verifyComplete();
    }

    @Test
    void shouldDeleteSession() {
        SessionEntity session = new SessionEntity();
        session.setSessionId("s-del");
        repository.save(session).block();

        repository.deleteBySessionId("s-del").block();

        StepVerifier.create(repository.findBySessionId("s-del"))
                .verifyComplete();
    }
}
