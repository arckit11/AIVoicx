package com.vnova.core.memory;

import com.vnova.core.memory.entity.MemorySnapshotEntity;
import com.vnova.core.memory.repository.InMemoryMemoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for InMemoryMemoryRepository.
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
        snap1.setSessionId("s1");
        snap1.setContextJson("{\"turn\":1}");
        snap1.setCreatedAt(java.time.Instant.parse("2026-01-01T10:00:00Z"));
        repository.save(snap1);

        MemorySnapshotEntity snap2 = new MemorySnapshotEntity();
        snap2.setSessionId("s1");
        snap2.setContextJson("{\"turn\":2}");
        snap2.setCreatedAt(java.time.Instant.parse("2026-01-01T10:01:00Z"));
        repository.save(snap2);

        Optional<MemorySnapshotEntity> latest = repository.findTopBySessionIdOrderByCreatedAtDesc("s1");
        assertTrue(latest.isPresent());
        assertEquals("{\"turn\":2}", latest.get().getContextJson());
    }

    @Test
    void shouldReturnEmptyForUnknownSession() {
        Optional<MemorySnapshotEntity> found = repository.findTopBySessionIdOrderByCreatedAtDesc("unknown");
        assertTrue(found.isEmpty());
    }

    @Test
    void shouldIsolateSessionSnapshots() {
        MemorySnapshotEntity snapA = new MemorySnapshotEntity();
        snapA.setSessionId("session-a");
        snapA.setContextJson("{\"a\":true}");
        repository.save(snapA);

        MemorySnapshotEntity snapB = new MemorySnapshotEntity();
        snapB.setSessionId("session-b");
        snapB.setContextJson("{\"b\":true}");
        repository.save(snapB);

        Optional<MemorySnapshotEntity> foundA = repository.findTopBySessionIdOrderByCreatedAtDesc("session-a");
        Optional<MemorySnapshotEntity> foundB = repository.findTopBySessionIdOrderByCreatedAtDesc("session-b");

        assertTrue(foundA.isPresent());
        assertTrue(foundB.isPresent());
        assertEquals("{\"a\":true}", foundA.get().getContextJson());
        assertEquals("{\"b\":true}", foundB.get().getContextJson());
    }

    @Test
    void shouldInitializeFieldsOnSave() {
        MemorySnapshotEntity entity = new MemorySnapshotEntity();
        entity.setSessionId("s2");
        entity.setContextJson("{}");
        repository.save(entity);

        Optional<MemorySnapshotEntity> found = repository.findTopBySessionIdOrderByCreatedAtDesc("s2");
        assertTrue(found.isPresent());
        assertNotNull(found.get().getSnapshotId(), "snapshotId should be initialized");
        assertNotNull(found.get().getCreatedAt(), "createdAt should be initialized");
    }
}
