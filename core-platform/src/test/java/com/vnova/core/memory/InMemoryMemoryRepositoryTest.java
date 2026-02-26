package com.vnova.core.memory;

import com.vnova.core.memory.entity.MemorySnapshotEntity;
import com.vnova.core.memory.repository.InMemoryMemoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import reactor.test.StepVerifier;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for InMemoryMemoryRepository (Reactive).
 */
class InMemoryMemoryRepositoryTest {

    private InMemoryMemoryRepository repository;

    @BeforeEach
    void setUp() {
        repository = new InMemoryMemoryRepository();
    }

    @Test
    void shouldSaveAndFindLatestSnapshot() {
        MemorySnapshotEntity snap1 = new MemorySnapshotEntity();
        snap1.setTenantId("tenant-a");
        snap1.setSessionId("s1");
        snap1.setContextJson("{\"turn\":1}");
        snap1.setCreatedAt(Instant.parse("2026-01-01T10:00:00Z"));
        repository.save(snap1).block();

        MemorySnapshotEntity snap2 = new MemorySnapshotEntity();
        snap2.setTenantId("tenant-a");
        snap2.setSessionId("s1");
        snap2.setContextJson("{\"turn\":2}");
        snap2.setCreatedAt(Instant.parse("2026-01-01T10:01:00Z"));
        repository.save(snap2).block();

        StepVerifier.create(repository.findTopByTenantIdAndSessionIdOrderByCreatedAtDesc("tenant-a", "s1"))
                .assertNext(latest -> {
                    assertEquals("{\"turn\":2}", latest.getContextJson());
                })
                .verifyComplete();
    }

    @Test
    void shouldReturnEmptyForUnknownSession() {
        StepVerifier.create(repository.findTopByTenantIdAndSessionIdOrderByCreatedAtDesc("tenant-a", "unknown"))
                .verifyComplete();
    }

    @Test
    void shouldIsolateSessionSnapshots() {
        MemorySnapshotEntity snapA = new MemorySnapshotEntity();
        snapA.setTenantId("tenant-a");
        snapA.setSessionId("session-a");
        snapA.setContextJson("{\"a\":true}");
        snapA.setCreatedAt(Instant.now());
        repository.save(snapA).block();

        MemorySnapshotEntity snapB = new MemorySnapshotEntity();
        snapB.setTenantId("tenant-a");
        snapB.setSessionId("session-b");
        snapB.setContextJson("{\"b\":true}");
        snapB.setCreatedAt(Instant.now());
        repository.save(snapB).block();

        StepVerifier.create(repository.findTopByTenantIdAndSessionIdOrderByCreatedAtDesc("tenant-a", "session-a"))
                .assertNext(foundA -> assertEquals("{\"a\":true}", foundA.getContextJson()))
                .verifyComplete();

        StepVerifier.create(repository.findTopByTenantIdAndSessionIdOrderByCreatedAtDesc("tenant-a", "session-b"))
                .assertNext(foundB -> assertEquals("{\"b\":true}", foundB.getContextJson()))
                .verifyComplete();
    }

    @Test
    void shouldFindByIdOnlyWithinTenantScope() {
        MemorySnapshotEntity snapshot = new MemorySnapshotEntity();
        snapshot.setTenantId("tenant-a");
        snapshot.setSessionId("session-1");
        snapshot.setContextJson("{\"scope\":\"tenant-a\"}");
        snapshot.setCreatedAt(Instant.now());

        MemorySnapshotEntity saved = repository.save(snapshot).block();
        assertNotNull(saved);
        assertNotNull(saved.getSnapshotId());

        StepVerifier.create(repository.findByIdAndTenantId(saved.getSnapshotId(), "tenant-a"))
                .assertNext(found -> assertEquals("tenant-a", found.getTenantId()))
                .verifyComplete();

        StepVerifier.create(repository.findByIdAndTenantId(saved.getSnapshotId(), "tenant-b"))
                .verifyComplete();
    }
}
