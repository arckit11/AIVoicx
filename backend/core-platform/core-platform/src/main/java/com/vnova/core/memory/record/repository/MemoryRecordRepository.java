package com.vnova.core.memory.record.repository;

import com.vnova.core.memory.record.model.MemoryRecordQuery;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;

/**
 * Repository abstraction for append-only memory record storage.
 */
public interface MemoryRecordRepository {

    Mono<StoredMemoryRecord> append(StoredMemoryRecord draft, Long expectedPreviousVersion, boolean createOnly);

    Mono<StoredMemoryRecord> findLatest(String namespace, String key);

    Mono<StoredMemoryRecord> findByVersion(String namespace, String key, long version);

    Flux<StoredMemoryRecord> findHistory(String namespace, String key);

    Flux<StoredMemoryRecord> query(String tenantId, MemoryRecordQuery query);

    Mono<Long> purgeExpired(Instant now);

    Mono<Long> trimHistory(String namespace, String key, int maxVersionsToKeep);
}
