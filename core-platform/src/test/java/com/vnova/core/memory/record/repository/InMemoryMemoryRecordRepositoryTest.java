package com.vnova.core.memory.record.repository;

import com.vnova.core.memory.record.exception.MemoryRecordConflictException;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;

import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class InMemoryMemoryRecordRepositoryTest {

    private final InMemoryMemoryRecordRepository repository = new InMemoryMemoryRecordRepository();

    @Test
    void appendsWithStrictVersionOrdering() {
        StoredMemoryRecord v1 = repository.append(draft("ns:a:s", "k1", "sum-1", null, false), null, true).block();
        StoredMemoryRecord v2 = repository.append(draft("ns:a:s", "k1", "sum-2", null, false), 1L, false).block();

        assertEquals(1L, v1.version());
        assertEquals(2L, v2.version());
    }

    @Test
    void enforcesOptimisticLock() {
        repository.append(draft("ns:a:s", "k2", "sum-1", null, false), null, true).block();
        assertThrows(MemoryRecordConflictException.class,
                () -> repository.append(draft("ns:a:s", "k2", "sum-2", null, false), 99L, false).block());
    }

    @Test
    void supportsIdempotentWrites() {
        StoredMemoryRecord first = repository
                .append(draft("ns:a:s", "k3", "same", "idem-1", false), null, true)
                .block();
        StoredMemoryRecord second = repository
                .append(draft("ns:a:s", "k3", "same", "idem-1", false), null, true)
                .block();

        assertEquals(first.id(), second.id());
        assertEquals(first.version(), second.version());
    }

    @Test
    void handlesParallelWritesWithUniqueVersions() {
        int writes = 20;
        Set<Long> versions = Flux.range(0, writes)
                .flatMap(i -> repository.append(draft("ns:a:parallel", "k4", "sum-" + i, null, false), null, i == 0))
                .map(StoredMemoryRecord::version)
                .collect(Collectors.toSet())
                .block();

        assertEquals(writes, versions.size());
        assertEquals(1L, versions.stream().min(Long::compareTo).orElse(0L));
        assertEquals((long) writes, versions.stream().max(Long::compareTo).orElse(0L));
    }

    private StoredMemoryRecord draft(String namespace, String key, String checksum, String idempotencyKey, boolean deleted) {
        return new StoredMemoryRecord(
                UUID.randomUUID(),
                namespace,
                "core",
                "agent",
                "session",
                null,
                key,
                "enc",
                0,
                Instant.now(),
                Instant.now(),
                300,
                Instant.now().plusSeconds(300),
                Map.of(),
                "tester",
                checksum,
                deleted,
                idempotencyKey);
    }
}
