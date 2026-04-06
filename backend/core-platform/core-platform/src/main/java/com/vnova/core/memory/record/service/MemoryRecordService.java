package com.vnova.core.memory.record.service;

import com.vnova.core.memory.record.api.CreateMemoryRecordRequest;
import com.vnova.core.memory.record.api.MemoryRecordQueryResponse;
import com.vnova.core.memory.record.api.MemoryRecordResponse;
import com.vnova.core.memory.record.api.RollbackMemoryRecordRequest;
import com.vnova.core.memory.record.api.UpdateMemoryRecordRequest;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Service contract for versioned deterministic memory records.
 */
public interface MemoryRecordService {

    Mono<MemoryRecordResponse> create(CreateMemoryRecordRequest request);

    Mono<MemoryRecordResponse> update(String namespace, String key, UpdateMemoryRecordRequest request);

    Mono<MemoryRecordResponse> softDelete(String namespace, String key, Long expectedVersion, String deletedBy, String reason);

    Mono<MemoryRecordResponse> get(String namespace, String key, Long version);

    Flux<MemoryRecordResponse> history(String namespace, String key, int page, int size);

    Mono<MemoryRecordQueryResponse> query(String namespace, String agent, String session, Long version, int page, int size);

    Mono<MemoryRecordResponse> rollback(String namespace, String key, RollbackMemoryRecordRequest request);

    Mono<Long> purgeExpiredRecords();
}
