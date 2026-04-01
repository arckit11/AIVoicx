package com.vnova.core.memory.record.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.vnova.core.memory.record.api.CreateMemoryRecordRequest;
import com.vnova.core.memory.record.api.MemoryRecordQueryResponse;
import com.vnova.core.memory.record.api.MemoryRecordResponse;
import com.vnova.core.memory.record.api.RollbackMemoryRecordRequest;
import com.vnova.core.memory.record.api.UpdateMemoryRecordRequest;
import com.vnova.core.memory.record.cache.MemoryReadCache;
import com.vnova.core.memory.record.config.MemoryRecordProperties;
import com.vnova.core.memory.record.crypto.MemoryEncryptionService;
import com.vnova.core.memory.record.exception.MemoryRecordConflictException;
import com.vnova.core.memory.record.exception.MemoryRecordNotFoundException;
import com.vnova.core.memory.record.exception.MemoryRecordValidationException;
import com.vnova.core.memory.record.metrics.MemoryRecordMetrics;
import com.vnova.core.memory.record.model.MemoryNamespace;
import com.vnova.core.memory.record.model.MemoryRecord;
import com.vnova.core.memory.record.model.MemoryRecordQuery;
import com.vnova.core.memory.record.repository.MemoryRecordRepository;
import com.vnova.core.memory.record.repository.StoredMemoryRecord;
import com.vnova.core.memory.record.security.MemoryAuthorizationService;
import com.vnova.core.memory.record.validation.MemoryRecordRequestValidator;

import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationRegistry;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

/**
 * Default implementation for deterministic memory-record operations.
 */
@Service
@ConditionalOnProperty(prefix = "vnova.memory.record", name = "enabled", havingValue = "true", matchIfMissing = true)
public class DefaultMemoryRecordService implements MemoryRecordService {

    private static final Logger log = LoggerFactory.getLogger(DefaultMemoryRecordService.class);

    private final MemoryRecordRepository repository;
    private final MemoryEncryptionService encryptionService;
    private final MemoryRecordRequestValidator validator;
    private final MemoryAuthorizationService authorizationService;
    private final MemoryRecordMetrics metrics;
    private final MemoryReadCache cache;
    private final MemoryRecordProperties properties;
    private final ObservationRegistry observationRegistry;
    private final ObjectMapper objectMapper;
    private final ObjectMapper checksumMapper;
    private final String defaultServiceName;

    public DefaultMemoryRecordService(MemoryRecordRepository repository,
            MemoryEncryptionService encryptionService,
            MemoryRecordRequestValidator validator,
            MemoryAuthorizationService authorizationService,
            MemoryRecordMetrics metrics,
            MemoryReadCache cache,
            MemoryRecordProperties properties,
            ObservationRegistry observationRegistry,
            ObjectMapper objectMapper,
            @Value("${service.name:core-platform}") String defaultServiceName) {
        this.repository = repository;
        this.encryptionService = encryptionService;
        this.validator = validator;
        this.authorizationService = authorizationService;
        this.metrics = metrics;
        this.cache = cache;
        this.properties = properties;
        this.observationRegistry = observationRegistry;
        this.objectMapper = objectMapper;
        this.defaultServiceName = defaultServiceName;
        this.checksumMapper = objectMapper.copy()
                .configure(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS, true)
                .configure(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY, true);
    }

    @Override
    public Mono<MemoryRecordResponse> create(CreateMemoryRecordRequest request) {
        MemoryNamespace namespace = resolveNamespace(
                request.namespace(), request.service(), request.agent(), request.session(), request.user());
        final MemoryNamespace tenantNamespace = requireTenantScopedNamespace(namespace);
        validator.validateCreate(request, tenantNamespace);

        return authorizationService.assertWriteAccess(tenantNamespace)
                .flatMap(actor -> observe("memory.create",
                        doCreate(tenantNamespace, request, actor)))
                .map(MemoryRecordResponse::from);
    }

    @Override
    public Mono<MemoryRecordResponse> update(String namespaceText, String key, UpdateMemoryRecordRequest request) {
        MemoryNamespace namespace = parseAndRequireTenantScopedNamespace(namespaceText);
        validator.validateUpdate(request, namespace);

        return authorizationService.assertWriteAccess(namespace)
                .flatMap(actor -> observe("memory.update",
                        doUpdate(namespace, key, request, actor)))
                .map(MemoryRecordResponse::from);
    }

    @Override
    public Mono<MemoryRecordResponse> softDelete(String namespaceText, String key, Long expectedVersion,
            String deletedBy,
            String reason) {
        if (expectedVersion == null || expectedVersion < 1) {
            return Mono.error(new MemoryRecordValidationException("expectedVersion must be >= 1"));
        }
        MemoryNamespace namespace = parseAndRequireTenantScopedNamespace(namespaceText);

        return authorizationService.assertWriteAccess(namespace)
                .flatMap(actor -> observe("memory.delete",
                        doSoftDelete(namespace, key, expectedVersion, deletedBy, reason, actor)))
                .map(MemoryRecordResponse::from);
    }

    @Override
    public Mono<MemoryRecordResponse> get(String namespaceText, String key, Long version) {
        MemoryNamespace namespace = parseAndRequireTenantScopedNamespace(namespaceText);
        return authorizationService.assertReadAccess(namespace)
                .flatMap(actor -> observe("memory.read",
                        doGet(namespace.canonical(), key, version)))
                .map(MemoryRecordResponse::from);
    }

    @Override
    public Flux<MemoryRecordResponse> history(String namespaceText, String key, int page, int size) {
        MemoryNamespace namespace = parseAndRequireTenantScopedNamespace(namespaceText);
        validator.validatePage(page, size);

        return authorizationService.assertReadAccess(namespace)
                .flatMapMany(actor -> {
                    Observation observation = Observation.start("memory.history", observationRegistry);
                    return repository.findHistory(namespace.canonical(), key).collectList()
                            .map(records -> paginate(records, page, size))
                            .doOnSuccess(ignored -> observation.stop())
                            .doOnError(error -> observation.error(error).stop())
                            .flatMapMany(Flux::fromIterable)
                            .map(this::toDomain)
                            .doOnNext(record -> metrics.incrementReads());
                })
                .map(MemoryRecordResponse::from);
    }

    @Override
    public Mono<MemoryRecordQueryResponse> query(String namespaceText, String agent, String session, Long version,
            int page,
            int size) {
        validator.validatePage(page, size);
        if (isBlank(namespaceText)) {
            return Mono.error(new IllegalArgumentException("namespace is required"));
        }

        MemoryNamespace namespace = parseAndRequireTenantScopedNamespace(namespaceText);
        if (!isBlank(agent) && !agent.equals(namespace.agent())) {
            return Mono.error(new IllegalArgumentException("agent filter must match namespace agent segment"));
        }
        if (!isBlank(session) && !session.equals(namespace.session())) {
            return Mono.error(new IllegalArgumentException("session filter must match namespace session segment"));
        }

        return authorizationService.assertReadAccess(namespace).flatMap(actor -> observe("memory.query",
                repository.query(actor,
                        new MemoryRecordQuery(actor, namespace.canonical(), namespace.agent(), namespace.session(),
                                version, page,
                                size))
                        .collectList()
                        .map(records -> normalizeQuery(records, version))
                        .map(records -> pageSlice(records, page, size))
                        .map(pageData -> new MemoryRecordQueryResponse(
                                pageData.items().stream().map(this::toDomain).map(MemoryRecordResponse::from).toList(),
                                page,
                                size,
                                pageData.total())))
                .doOnSuccess(response -> metrics.incrementReads()));
    }

    @Override
    public Mono<MemoryRecordResponse> rollback(String namespaceText, String key, RollbackMemoryRecordRequest request) {
        MemoryNamespace namespace = parseAndRequireTenantScopedNamespace(namespaceText);

        return authorizationService.assertWriteAccess(namespace)
                .flatMap(actor -> observe("memory.rollback",
                        doRollback(namespace, key, request, actor)))
                .map(MemoryRecordResponse::from);
    }

    @Override
    public Mono<Long> purgeExpiredRecords() {
        return observe("memory.expiry.cleanup",
                repository.purgeExpired(Instant.now())
                        .doOnNext(metrics::incrementExpiredRemoved));
    }

    private Mono<MemoryRecord> doCreate(MemoryNamespace namespace, CreateMemoryRecordRequest request, String actor) {
        int ttlSeconds = validator.resolveTtl(request.ttlSeconds());
        String canonicalJson = canonicalJson(request.value());
        String checksum = checksum(canonicalJson);
        Instant expiresAt = Instant.now().plusSeconds(ttlSeconds);
        String createdBy = isBlank(request.createdBy()) ? actor : request.createdBy();
        
        // Corrected: use request.key() instead of undefined 'key'
        long seed = (namespace.canonical() + request.key() + System.nanoTime()).hashCode();
        
        StoredMemoryRecord draft = new StoredMemoryRecord(
                DeterministicUUID.fromSeed(seed),
                namespace.canonical(),
                namespace.service(),
                namespace.agent(),
                namespace.session(),
                namespace.user(),
                request.key(),
                encryptionService.encrypt(canonicalJson),
                0,
                Instant.now(),
                Instant.now(),
                ttlSeconds,
                expiresAt,
                request.metadata(),
                createdBy,
                checksum,
                false,
                request.idempotencyKey());

        return withWriteRetry(repository.append(draft, null, true))
                .flatMap(stored -> repository
                        .trimHistory(namespace.canonical(), request.key(), properties.getMaxHistoryPerKey())
                        .thenReturn(stored))
                .map(this::toDomain)
                .doOnNext(record -> {
                    cache.invalidate(namespace.canonical(), request.key());
                    cache.put(record, null);
                    cache.put(record, record.version());
                    metrics.incrementWrites();
                    log.info("[MEMORY] op=create namespace={} key={} version={} checksum={} createdBy={}",
                            record.namespace(), record.key(), record.version(), record.checksum(), record.createdBy());
                })
                .doOnError(MemoryRecordConflictException.class, ex -> metrics.incrementConflicts());
    }

    private Mono<MemoryRecord> doUpdate(MemoryNamespace namespace, String key, UpdateMemoryRecordRequest request,
            String actor) {
        int ttlSeconds = validator.resolveTtl(request.ttlSeconds());
        String canonicalJson = canonicalJson(request.value());
        String checksum = checksum(canonicalJson);
        Instant expiresAt = Instant.now().plusSeconds(ttlSeconds);
        String createdBy = isBlank(request.updatedBy()) ? actor : request.updatedBy();
        
        long seed = (namespace.canonical() + key + System.nanoTime()).hashCode();
        
        StoredMemoryRecord draft = new StoredMemoryRecord(
                DeterministicUUID.fromSeed(seed),
                namespace.canonical(),
                namespace.service(),
                namespace.agent(),
                namespace.session(),
                namespace.user(),
                key,
                encryptionService.encrypt(canonicalJson),
                0,
                Instant.now(),
                Instant.now(),
                ttlSeconds,
                expiresAt,
                request.metadata(),
                createdBy,
                checksum,
                false,
                request.idempotencyKey());

        return withWriteRetry(repository.append(draft, request.expectedVersion(), false))
                .flatMap(stored -> repository.trimHistory(namespace.canonical(), key, properties.getMaxHistoryPerKey())
                        .thenReturn(stored))
                .map(this::toDomain)
                .doOnNext(record -> {
                    cache.invalidate(namespace.canonical(), key);
                    cache.put(record, null);
                    cache.put(record, record.version());
                    metrics.incrementWrites();
                    log.info(
                            "[MEMORY] op=update namespace={} key={} version={} expectedVersion={} checksum={} updatedBy={}",
                            record.namespace(), record.key(), record.version(), request.expectedVersion(),
                            record.checksum(),
                            createdBy);
                })
                .doOnError(MemoryRecordConflictException.class, ex -> metrics.incrementConflicts());
    }

    private Mono<MemoryRecord> doSoftDelete(MemoryNamespace namespace, String key, long expectedVersion,
            String deletedBy,
            String reason, String actor) {
        Map<String, String> metadata = new LinkedHashMap<>();
        if (!isBlank(reason)) {
            metadata.put("deleteReason", reason);
        }
        metadata.put("deleted", "true");

        String createdBy = isBlank(deletedBy) ? actor : deletedBy;
        String payload = "{\"deleted\":true}";
        long seed = (namespace.canonical() + key + System.nanoTime()).hashCode();
        
        StoredMemoryRecord draft = new StoredMemoryRecord(
                DeterministicUUID.fromSeed(seed),
                namespace.canonical(),
                namespace.service(),
                namespace.agent(),
                namespace.session(),
                namespace.user(),
                key,
                encryptionService.encrypt(payload),
                0,
                Instant.now(),
                Instant.now(),
                properties.getDefaultTtlSeconds(),
                Instant.now().plusSeconds(properties.getDefaultTtlSeconds()),
                metadata,
                createdBy,
                checksum(payload),
                true,
                null);

        return withWriteRetry(repository.append(draft, expectedVersion, false))
                .flatMap(stored -> repository.trimHistory(namespace.canonical(), key, properties.getMaxHistoryPerKey())
                        .thenReturn(stored))
                .map(this::toDomain)
                .doOnNext(record -> {
                    cache.invalidate(namespace.canonical(), key);
                    metrics.incrementWrites();
                    log.info("[MEMORY] op=soft-delete namespace={} key={} version={} expectedVersion={} deletedBy={}",
                            record.namespace(), record.key(), record.version(), expectedVersion, createdBy);
                })
                .doOnError(MemoryRecordConflictException.class, ex -> metrics.incrementConflicts());
    }

    private Mono<MemoryRecord> doGet(String namespace, String key, Long version) {
        MemoryRecord cached = cache.get(namespace, key, version);
        if (cached != null) {
            metrics.markCacheHit();
            metrics.incrementReads();
            return ensureReadable(cached, namespace, key, version);
        }

        metrics.markCacheMiss();
        Mono<StoredMemoryRecord> source = version == null
                ? repository.findLatest(namespace, key)
                : repository.findByVersion(namespace, key, version);

        return source.switchIfEmpty(Mono.error(new MemoryRecordNotFoundException(namespace, key, version)))
                .map(this::toDomain)
                .flatMap(record -> ensureReadable(record, namespace, key, version))
                .doOnNext(record -> {
                    cache.put(record, version);
                    if (version == null) {
                        cache.put(record, record.version());
                    }
                    metrics.incrementReads();
                    log.debug("[MEMORY] op=read namespace={} key={} version={} checksum={}",
                            record.namespace(), record.key(), record.version(), record.checksum());
                });
    }

    private Mono<MemoryRecord> doRollback(MemoryNamespace namespace, String key, RollbackMemoryRecordRequest request,
            String actor) {
        return Mono.zip(
                repository.findByVersion(namespace.canonical(), key, request.targetVersion())
                        .switchIfEmpty(Mono.error(new MemoryRecordNotFoundException(
                                namespace.canonical(), key, request.targetVersion()))),
                repository.findLatest(namespace.canonical(), key)
                        .switchIfEmpty(Mono.error(new MemoryRecordNotFoundException(namespace.canonical(), key, null))))
                .flatMap(tuple -> {
                    StoredMemoryRecord target = tuple.getT1();
                    StoredMemoryRecord latest = tuple.getT2();

                    Map<String, String> metadata = new LinkedHashMap<>(target.metadata());
                    metadata.put("rollbackFromVersion", String.valueOf(request.targetVersion()));
                    long seed = (namespace.canonical() + key + System.nanoTime()).hashCode();
                    String rolledBackBy = isBlank(request.rolledBackBy()) ? actor : request.rolledBackBy();
                    
                    StoredMemoryRecord draft = new StoredMemoryRecord(
                            DeterministicUUID.fromSeed(seed),
                            namespace.canonical(),
                            namespace.service(),
                            namespace.agent(),
                            namespace.session(),
                            namespace.user(),
                            key,
                            target.encryptedValue(),
                            0,
                            Instant.now(),
                            Instant.now(),
                            target.ttlSeconds(),
                            Instant.now().plusSeconds(target.ttlSeconds()),
                            metadata,
                            rolledBackBy,
                            target.checksum(),
                            false,
                            null);

                    return withWriteRetry(repository.append(draft, latest.version(), false))
                            .flatMap(stored -> repository.trimHistory(namespace.canonical(), key,
                                    properties.getMaxHistoryPerKey()).thenReturn(stored));
                })
                .map(this::toDomain)
                .doOnNext(record -> {
                    cache.invalidate(namespace.canonical(), key);
                    cache.put(record, null);
                    cache.put(record, record.version());
                    metrics.incrementWrites();
                    log.info("[MEMORY] op=rollback namespace={} key={} version={} targetVersion={} rolledBackBy={}",
                            record.namespace(), record.key(), record.version(), request.targetVersion(),
                            record.createdBy());
                })
                .doOnError(MemoryRecordConflictException.class, ex -> metrics.incrementConflicts());
    }

    private List<StoredMemoryRecord> normalizeQuery(List<StoredMemoryRecord> records, Long version) {
        if (version != null) {
            return records.stream()
                    .filter(record -> !record.deleted())
                    .toList();
        }

        Map<String, StoredMemoryRecord> latestByKey = new LinkedHashMap<>();
        records.stream()
                .sorted(Comparator.comparingLong(StoredMemoryRecord::version).reversed())
                .forEach(record -> {
                    String composite = record.namespace() + "|" + record.key();
                    latestByKey.putIfAbsent(composite, record);
                });

        return latestByKey.values().stream()
                .filter(record -> !record.deleted())
                .sorted(Comparator.comparing(StoredMemoryRecord::updatedAt).reversed())
                .toList();
    }

    private PageData<StoredMemoryRecord> pageSlice(List<StoredMemoryRecord> records, int page, int size) {
        int from = page * size;
        if (from >= records.size()) {
            return new PageData<>(List.of(), records.size());
        }
        int to = Math.min(records.size(), from + size);
        return new PageData<>(records.subList(from, to), records.size());
    }

    private <T> Mono<T> observe(String name, Mono<T> operation) {
        return Mono.defer(() -> {
            Observation observation = Observation.start(name, observationRegistry);
            return operation
                    .doOnSuccess(value -> observation.stop())
                    .doOnError(error -> observation.error(error).stop());
        });
    }

    private Mono<MemoryRecord> ensureReadable(MemoryRecord record, String namespace, String key, Long version) {
        if (record.deleted()) {
            return Mono.error(new MemoryRecordNotFoundException(namespace, key, version));
        }
        if (record.expiresAt() != null && record.expiresAt().isBefore(Instant.now())) {
            return Mono.error(new MemoryRecordNotFoundException(namespace, key, version));
        }
        return Mono.just(record);
    }

    private List<StoredMemoryRecord> paginate(List<StoredMemoryRecord> records, int page, int size) {
        int from = page * size;
        if (from >= records.size()) {
            return List.of();
        }
        int to = Math.min(records.size(), from + size);
        return records.subList(from, to);
    }

    private MemoryRecord toDomain(StoredMemoryRecord stored) {
        try {
            JsonNode value = objectMapper.readTree(encryptionService.decrypt(stored.encryptedValue()));
            return new MemoryRecord(
                    stored.id(),
                    stored.namespace(),
                    stored.service(),
                    stored.agent(),
                    stored.session(),
                    stored.user(),
                    stored.key(),
                    value,
                    stored.version(),
                    stored.createdAt(),
                    stored.updatedAt(),
                    stored.ttlSeconds(),
                    stored.expiresAt(),
                    stored.metadata(),
                    stored.createdBy(),
                    stored.checksum(),
                    stored.deleted(),
                    stored.idempotencyKey());
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to parse decrypted memory payload", ex);
        }
    }

    private MemoryNamespace resolveNamespace(String namespaceText, String service, String agent, String session,
            String user) {
        if (!isBlank(namespaceText)) {
            return requireTenantScopedNamespace(MemoryNamespace.parse(namespaceText));
        }

        String resolvedService = isBlank(service) ? defaultServiceName : service;
        if (isBlank(agent) || isBlank(session)) {
            throw new MemoryRecordValidationException(
                    "Either namespace must be provided or both agent and session must be set");
        }
        return requireTenantScopedNamespace(new MemoryNamespace(resolvedService, agent, session, user));
    }

    private MemoryNamespace parseAndRequireTenantScopedNamespace(String namespaceText) {
        if (isBlank(namespaceText)) {
            throw new IllegalArgumentException("namespace is required");
        }
        return requireTenantScopedNamespace(MemoryNamespace.parse(namespaceText));
    }

    private MemoryNamespace requireTenantScopedNamespace(MemoryNamespace namespace) {
        if (namespace.user() == null || namespace.user().isBlank()) {
            throw new IllegalArgumentException("namespace must include tenant user segment");
        }
        return namespace;
    }

    private String canonicalJson(JsonNode value) {
        try {
            return checksumMapper.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            throw new MemoryRecordValidationException("Failed to serialize value deterministically");
        }
    }

    private String checksum(String payload) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(payload.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(bytes.length * 2);
            for (byte b : bytes) {
                hex.append(Character.forDigit((b >> 4) & 0xF, 16));
                hex.append(Character.forDigit(b & 0xF, 16));
            }
            return hex.toString();
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to compute checksum", ex);
        }
    }

    private <T> Mono<T> withWriteRetry(Mono<T> operation) {
        int retries = properties.getWriteRetryAttempts();
        if (retries <= 0) {
            return operation;
        }

        return operation.retryWhen(Retry.max(retries)
                .filter(ex -> ex instanceof MemoryRecordConflictException));
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private record PageData<T>(List<T> items, long total) {
    }
}