package com.vnova.core.memory;

import com.vnova.core.memory.entity.MemorySnapshotEntity;
import com.vnova.core.memory.repository.InMemoryMemoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import reactor.test.StepVerifier;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for InMemoryMemoryRepository (Reactive).
 */
class InMemoryMemoryRepositoryTest {

    private static final UUID TENANT_A = UUID.fromString("00000000-0000-0000-0000-00000000000a");
    private static final UUID TENANT_B = UUID.fromString("00000000-0000-0000-0000-00000000000b");
    private static final UUID SESSION_1 = UUID.fromString("10000000-0000-0000-0000-000000000001");
    private static final UUID SESSION_A = UUID.fromString("10000000-0000-0000-0000-00000000000a");
    private static final UUID SESSION_B = UUID.fromString("10000000-0000-0000-0000-00000000000b");

    private InMemoryMemoryRepository repository;

    @BeforeEach
    void setUp() {
        repository = new InMemoryMemoryRepository();
    }

    @Test
    void shouldSaveAndFindLatestSnapshot() {
        MemorySnapshotEntity snap1 = new MemorySnapshotEntity();
        snap1.setTenantId(TENANT_A);
        snap1.setSessionId(SESSION_1);
        snap1.setContext("{\"turn\":1}");
        snap1.setCreatedAt(Instant.parse("2026-01-01T10:00:00Z"));
        repository.save(snap1).block();

        MemorySnapshotEntity snap2 = new MemorySnapshotEntity();
        snap2.setTenantId(TENANT_A);
        snap2.setSessionId(SESSION_1);
        snap2.setContext("{\"turn\":2}");
        snap2.setCreatedAt(Instant.parse("2026-01-01T10:01:00Z"));
        repository.save(snap2).block();

        StepVerifier.create(repository.findTopByTenantIdAndSessionIdOrderByCreatedAtDesc(TENANT_A, SESSION_1))
                .assertNext(latest -> {
                    assertEquals("{\"turn\":2}", latest.getContext());
                })
                .verifyComplete();
    }

    @Test
    void shouldReturnEmptyForUnknownSession() {
        StepVerifier.create(repository.findTopByTenantIdAndSessionIdOrderByCreatedAtDesc(TENANT_A,
                UUID.fromString("10000000-0000-0000-0000-ffffffffffff")))
                .verifyComplete();
    }

    @Test
    void shouldIsolateSessionSnapshots() {
        MemorySnapshotEntity snapA = new MemorySnapshotEntity();
        snapA.setTenantId(TENANT_A);
        snapA.setSessionId(SESSION_A);
        snapA.setContext("{\"a\":true}");
        snapA.setCreatedAt(Instant.now());
        repository.save(snapA).block();

        MemorySnapshotEntity snapB = new MemorySnapshotEntity();
        snapB.setTenantId(TENANT_A);
        snapB.setSessionId(SESSION_B);
        snapB.setContext("{\"b\":true}");
        snapB.setCreatedAt(Instant.now());
        repository.save(snapB).block();

        StepVerifier.create(repository.findTopByTenantIdAndSessionIdOrderByCreatedAtDesc(TENANT_A, SESSION_A))
                .assertNext(foundA -> assertEquals("{\"a\":true}", foundA.getContext()))
                .verifyComplete();

        StepVerifier.create(repository.findTopByTenantIdAndSessionIdOrderByCreatedAtDesc(TENANT_A, SESSION_B))
                .assertNext(foundB -> assertEquals("{\"b\":true}", foundB.getContext()))
                .verifyComplete();
    }

    @Test
    void shouldFindByIdOnlyWithinTenantScope() {
        MemorySnapshotEntity snapshot = new MemorySnapshotEntity();
        snapshot.setTenantId(TENANT_A);
        snapshot.setSessionId(SESSION_1);
        snapshot.setContext("{\"scope\":\"tenant-a\"}");
        snapshot.setCreatedAt(Instant.now());

        MemorySnapshotEntity saved = repository.save(snapshot).block();
        assertNotNull(saved);
        assertNotNull(saved.getId());

        StepVerifier.create(repository.findByIdAndTenantId(saved.getId(), TENANT_A))
                .assertNext(found -> assertEquals(TENANT_A, found.getTenantId()))
                .verifyComplete();

        StepVerifier.create(repository.findByIdAndTenantId(saved.getId(), TENANT_B))
                .verifyComplete();
    }
}
