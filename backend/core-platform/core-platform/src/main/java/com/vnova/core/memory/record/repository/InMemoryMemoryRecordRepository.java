package com.vnova.core.memory.record.repository;

import com.vnova.core.memory.record.exception.MemoryRecordConflictException;
import com.vnova.core.memory.record.model.MemoryRecordQuery;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Lock-safe in-memory append-only repository.
 *
 * <p>
 * This implementation is intentionally pluggable and additive. It isolates
 * memory-record behavior from existing conversation/session memory flows.
 * </p>
 */
@Repository
@ConditionalOnProperty(prefix = "vnova.memory.record", name = "enabled", havingValue = "true", matchIfMissing = true)
public class InMemoryMemoryRecordRepository implements MemoryRecordRepository {

    private final Map<String, NavigableMap<Long, StoredMemoryRecord>> storage = new ConcurrentHashMap<>();
    private final Map<String, ReentrantLock> locks = new ConcurrentHashMap<>();

    @Override
    public Mono<StoredMemoryRecord> append(StoredMemoryRecord draft, Long expectedPreviousVersion, boolean createOnly) {
        return Mono.fromCallable(() -> {
            String mapKey = compositeKey(draft.namespace(), draft.key());
            ReentrantLock lock = lockFor(mapKey);
            lock.lock();
            try {
                NavigableMap<Long, StoredMemoryRecord> history = historyFor(mapKey);
                StoredMemoryRecord latest = latest(history);

                StoredMemoryRecord idempotentExisting = resolveIdempotentExisting(history, draft);
                if (idempotentExisting != null) {
                    return idempotentExisting;
                }

                long currentVersion = latest == null ? 0 : latest.version();
                if (expectedPreviousVersion != null && expectedPreviousVersion.longValue() != currentVersion) {
                    throw new MemoryRecordConflictException(
                            "Version conflict for namespace='" + draft.namespace() + "' key='" + draft.key()
                                    + "'. expected=" + expectedPreviousVersion + " actual=" + currentVersion);
                }

                if (createOnly && latest != null && !latest.deleted()) {
                    throw new MemoryRecordConflictException(
                            "Create conflict for namespace='" + draft.namespace() + "' key='" + draft.key()
                                    + "': active record already exists");
                }

                Instant now = Instant.now();
                StoredMemoryRecord persisted = new StoredMemoryRecord(
                        draft.id(),
                        draft.namespace(),
                        draft.service(),
                        draft.agent(),
                        draft.session(),
                        draft.user(),
                        draft.key(),
                        draft.encryptedValue(),
                        currentVersion + 1,
                        now,
                        now,
                        draft.ttlSeconds(),
                        draft.expiresAt(),
                        draft.metadata(),
                        draft.createdBy(),
                        draft.checksum(),
                        draft.deleted(),
                        draft.idempotencyKey());

                history.put(persisted.version(), persisted);
                return persisted;
            } finally {
                lock.unlock();
            }
        }).subscribeOn(Schedulers.boundedElastic());
    }

    @Override
    public Mono<StoredMemoryRecord> findLatest(String namespace, String key) {
        return Mono.fromSupplier(() -> {
            NavigableMap<Long, StoredMemoryRecord> history = storage.get(compositeKey(namespace, key));
            return history == null ? null : latest(history);
        });
    }

    @Override
    public Mono<StoredMemoryRecord> findByVersion(String namespace, String key, long version) {
        return Mono.fromSupplier(() -> {
            NavigableMap<Long, StoredMemoryRecord> history = storage.get(compositeKey(namespace, key));
            return history == null ? null : history.get(version);
        });
    }

    @Override
    public Flux<StoredMemoryRecord> findHistory(String namespace, String key) {
        return Flux.defer(() -> {
            NavigableMap<Long, StoredMemoryRecord> history = storage.get(compositeKey(namespace, key));
            if (history == null) {
                return Flux.empty();
            }
            return Flux.fromIterable(history.descendingMap().values());
        });
    }

    @Override
    public Flux<StoredMemoryRecord> query(String tenantId, MemoryRecordQuery query) {
        return Flux.defer(() -> {
            if (isBlank(tenantId)) {
                return Flux.error(new IllegalArgumentException("tenantId is required"));
            }
            List<StoredMemoryRecord> matches = new ArrayList<>();
            for (NavigableMap<Long, StoredMemoryRecord> history : storage.values()) {
                for (StoredMemoryRecord record : history.values()) {
                    if (!tenantId.equals(record.user())) {
                        continue;
                    }
                    if (query.namespace() != null && !query.namespace().equals(record.namespace())) {
                        continue;
                    }
                    if (query.agent() != null && !query.agent().equals(record.agent())) {
                        continue;
                    }
                    if (query.session() != null && !query.session().equals(record.session())) {
                        continue;
                    }
                    if (query.version() != null && query.version().longValue() != record.version()) {
                        continue;
                    }
                    matches.add(record);
                }
            }

            matches.sort(Comparator.comparing(StoredMemoryRecord::updatedAt).reversed());
            return Flux.fromIterable(matches);
        });
    }

    @Override
    public Mono<Long> purgeExpired(Instant now) {
        return Mono.fromCallable(() -> {
            long removed = 0;
            for (String key : new ArrayList<>(storage.keySet())) {
                ReentrantLock lock = lockFor(key);
                lock.lock();
                try {
                    NavigableMap<Long, StoredMemoryRecord> history = storage.get(key);
                    if (history == null) {
                        continue;
                    }

                    List<Long> expiredVersions = history.values().stream()
                            .filter(record -> record.expiresAt() != null && record.expiresAt().isBefore(now))
                            .map(StoredMemoryRecord::version)
                            .toList();

                    for (Long version : expiredVersions) {
                        history.remove(version);
                        removed++;
                    }

                    if (history.isEmpty()) {
                        storage.remove(key);
                    }
                } finally {
                    lock.unlock();
                }
            }
            return removed;
        }).subscribeOn(Schedulers.boundedElastic());
    }

    @Override
    public Mono<Long> trimHistory(String namespace, String key, int maxVersionsToKeep) {
        return Mono.fromCallable(() -> {
            if (maxVersionsToKeep < 1) {
                return 0L;
            }

            String mapKey = compositeKey(namespace, key);
            ReentrantLock lock = lockFor(mapKey);
            lock.lock();
            try {
                NavigableMap<Long, StoredMemoryRecord> history = storage.get(mapKey);
                if (history == null || history.size() <= maxVersionsToKeep) {
                    return 0L;
                }

                long removed = 0;
                while (history.size() > maxVersionsToKeep) {
                    Long oldestVersion = history.firstKey();
                    history.remove(oldestVersion);
                    removed++;
                }
                return removed;
            } finally {
                lock.unlock();
            }
        }).subscribeOn(Schedulers.boundedElastic());
    }

    private StoredMemoryRecord latest(NavigableMap<Long, StoredMemoryRecord> history) {
        return history.isEmpty() ? null : history.lastEntry().getValue();
    }

    private StoredMemoryRecord resolveIdempotentExisting(NavigableMap<Long, StoredMemoryRecord> history,
            StoredMemoryRecord draft) {
        if (isBlank(draft.idempotencyKey())) {
            return null;
        }

        for (StoredMemoryRecord existing : history.descendingMap().values()) {
            if (!draft.idempotencyKey().equals(existing.idempotencyKey())) {
                continue;
            }

            if (draft.checksum().equals(existing.checksum()) && draft.deleted() == existing.deleted()) {
                return existing;
            }

            throw new MemoryRecordConflictException(
                    "Idempotency key conflict for namespace='" + draft.namespace() + "' key='" + draft.key() + "'");
        }

        return null;
    }

    private ReentrantLock lockFor(String key) {
        return locks.computeIfAbsent(key, ignored -> new ReentrantLock());
    }

    private NavigableMap<Long, StoredMemoryRecord> historyFor(String compositeKey) {
        return storage.computeIfAbsent(compositeKey, ignored -> new java.util.concurrent.ConcurrentSkipListMap<>());
    }

    private String compositeKey(String namespace, String key) {
        return namespace + "\u0000" + key;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
