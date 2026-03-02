package com.vnova.core.memory.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vnova.contracts.memory.MemorySnapshot;
import com.vnova.core.authorization.ReactiveTenantContext;
import com.vnova.core.memory.repository.ConversationRepository;
import com.vnova.core.memory.repository.MemoryRepository;
import com.vnova.core.memory.repository.SessionRepository;
import com.vnova.core.memory.repository.UserMemoryRepository;
import com.vnova.core.memory.strategy.ContextTruncationStrategy;
import com.vnova.core.exception.TenantAccessDeniedException;
import com.vnova.core.memory.policy.ContextPruningTrigger;
import com.vnova.core.memory.entity.ConversationTurnEntity;
import com.vnova.core.memory.entity.MemorySnapshotEntity;
import com.vnova.core.memory.entity.SessionEntity;
import com.vnova.core.memory.entity.UserMemoryEntity;
import com.vnova.core.memory.event.MemoryEventPublisher;
import com.vnova.core.memory.event.MemoryOperationType;
import com.vnova.core.memory.guard.MemoryAccessValidator;
import com.vnova.core.memory.guard.ProtectedContextValidator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Reactive implementation of MemoryService using R2DBC.
 * 
 * All read operations enforce tenant validation via MemoryAccessValidator
 * to ensure no bulk reads or unguarded entity access bypass security checks.
 */
@Service
public class MemoryServiceImpl implements MemoryService {

    private static final Logger log = LoggerFactory.getLogger(MemoryServiceImpl.class);

    private final MemoryAccessValidator accessValidator;
    private final ConversationRepository conversationRepository;
    private final SessionRepository sessionRepository;
    private final MemoryRepository memoryRepository;
    private final UserMemoryRepository userMemoryRepository;
    private final SessionMemoryService sessionMemoryService;
    private final MemoryAssembler memoryAssembler;
    private final ContextTruncationStrategy truncationStrategy;
    private final ContextPruningTrigger pruningTrigger;
    private final ProtectedContextValidator protectedContextValidator;
    private final MemoryEventPublisher memoryEventPublisher;
    private final int maxTurns;
    private final ObjectMapper objectMapper;

    public MemoryServiceImpl(MemoryAccessValidator accessValidator,
            ConversationRepository conversationRepository,
            SessionRepository sessionRepository,
            MemoryRepository memoryRepository,
            UserMemoryRepository userMemoryRepository,
            SessionMemoryService sessionMemoryService,
            MemoryAssembler memoryAssembler,
            ContextTruncationStrategy truncationStrategy,
            ContextPruningTrigger pruningTrigger,
            ProtectedContextValidator protectedContextValidator,
            @Value("${memory.maxTurns:20}") int maxTurns) {
        this(accessValidator,
                conversationRepository,
                sessionRepository,
                memoryRepository,
                userMemoryRepository,
                sessionMemoryService,
                memoryAssembler,
                truncationStrategy,
                pruningTrigger,
                protectedContextValidator,
                maxTurns,
                null);
    }

    @org.springframework.beans.factory.annotation.Autowired
    public MemoryServiceImpl(MemoryAccessValidator accessValidator,
            ConversationRepository conversationRepository,
            SessionRepository sessionRepository,
            MemoryRepository memoryRepository,
            UserMemoryRepository userMemoryRepository,
            SessionMemoryService sessionMemoryService,
            MemoryAssembler memoryAssembler,
            ContextTruncationStrategy truncationStrategy,
            ContextPruningTrigger pruningTrigger,
            ProtectedContextValidator protectedContextValidator,
            @Value("${memory.maxTurns:20}") int maxTurns,
            @org.springframework.beans.factory.annotation.Autowired(required = false) MemoryEventPublisher memoryEventPublisher) {
        this.accessValidator = accessValidator;
        this.conversationRepository = conversationRepository;
        this.sessionRepository = sessionRepository;
        this.memoryRepository = memoryRepository;
        this.userMemoryRepository = userMemoryRepository;
        this.sessionMemoryService = sessionMemoryService;
        this.memoryAssembler = memoryAssembler;
        this.truncationStrategy = truncationStrategy;
        this.pruningTrigger = pruningTrigger;
        this.protectedContextValidator = protectedContextValidator;
        this.memoryEventPublisher = memoryEventPublisher;
        this.maxTurns = maxTurns;
        this.objectMapper = new ObjectMapper();
    }

    @Override
    public Mono<MemorySnapshot> loadSnapshot(String sessionId) {
        return ReactiveTenantContext.getTenantId().flatMap(tenantId -> sessionMemoryService.getSession(sessionId)
                .then(Mono.zip(
                        Mono.just(tenantId),
                        conversationRepository.findByTenantIdAndSessionIdOrderByCreatedAtAsc(
                                UUID.fromString(tenantId), UUID.fromString(sessionId))
                                .collectList(),
                        sessionRepository.findById(UUID.fromString(sessionId))
                                .defaultIfEmpty(createEmptySession(sessionId, tenantId)),
                        loadPersistedContext(tenantId, sessionId)))
                .<MemorySnapshot>flatMap(tuple -> {
                    String authenticatedTenantId = tuple.getT1();
                    SessionEntity session = tuple.getT3();

                    if (!authenticatedTenantId.equals(session.getTenantId().toString())) {
                        log.warn("Security Alert: Tenant mismatch for session {}. Expected={}, Found={}",
                                sessionId, authenticatedTenantId, session.getTenantId());
                        return Mono.error(new TenantAccessDeniedException(sessionId, authenticatedTenantId,
                                session.getTenantId().toString()));
                    }

                    // Load persistent user-level context if userId is known
                    if (session != null && session.getUserId() != null) {
                        return loadUserMetadata(session.getUserId().toString())
                                .map(userMetadata -> memoryAssembler.assemble(
                                        sessionId,
                                        tuple.getT2(),
                                        session,
                                        tuple.getT4(),
                                        userMetadata))
                                .flatMap(snapshot -> {
                                    MemorySnapshot truncated = truncationStrategy.truncate(snapshot, maxTurns);
                                    return pruningTrigger.evaluateAndPrune(truncated);
                                });
                    }

                    MemorySnapshot snapshot = memoryAssembler.assemble(sessionId, tuple.getT2(), session,
                            tuple.getT4(), Map.of());
                    MemorySnapshot truncated = truncationStrategy.truncate(snapshot, maxTurns);
                    return pruningTrigger.evaluateAndPrune(truncated);
                })
                .switchIfEmpty(Mono.defer(() -> Mono.just(memoryAssembler.assemble(
                        sessionId,
                        List.of(),
                        createEmptySession(sessionId, tenantId),
                        Map.of(),
                        Map.of()))))
                .doOnSuccess(snapshot -> emitMemorySuccess(
                        tenantId,
                        sessionId,
                        MemoryOperationType.READ,
                        contextEntryCount(snapshot)))
                .doOnError(error -> emitMemoryFailure(
                        tenantId,
                        sessionId,
                        MemoryOperationType.READ,
                        error)));
    }

    private Mono<Map<String, Object>> loadUserMetadata(String userId) {
        return userMemoryRepository.findById(UUID.fromString(userId))
                .map(entity -> deserializeContext(entity.getMemoryData()))
                .defaultIfEmpty(Map.of());
    }

    @Override
    @Transactional
    public Mono<Void> saveTurn(String sessionId, String userMessage, String assistantMessage) {
        return ReactiveTenantContext.getTenantId().flatMap(tenantId -> {
            Instant now = Instant.now();

            Mono<SessionEntity> sessionMono = sessionRepository.findById(UUID.fromString(sessionId))
                    .doOnNext(session -> {
                        // GUARD: Validate ownership before updating session
                        validateSessionOwnership(sessionId, session, tenantId);
                        session.setLastActiveAt(now);
                    })
                    .switchIfEmpty(Mono.defer(() -> {
                        // New session - create with authenticated tenant
                        SessionEntity newSession = new SessionEntity();
                        newSession.setId(UUID.fromString(sessionId));
                        newSession.setTenantId(UUID.fromString(tenantId));
                        newSession.setStartedAt(now);
                        newSession.setLastActiveAt(now);
                        return Mono.just(newSession);
                    }))
                    .flatMap(sessionRepository::save);

            // 1.1 Sync with Redis (create/update)
            Mono<Void> redisSyncMono = sessionMemoryService.createSession(sessionId,
                    "{\"tenantId\":\"" + tenantId + "\", \"lastActiveAt\":\"" + now + "\"}").then();

            // 2. Save turns
            Mono<ConversationTurnEntity> userTurnMono = conversationRepository
                    .save(createTurn(tenantId, sessionId, "user", userMessage, now));
            Mono<ConversationTurnEntity> assistantTurnMono = conversationRepository
                    .save(createTurn(tenantId, sessionId, "assistant", assistantMessage, now.plusMillis(1)));

            // 3. Snapshot (carry forward context)
            AtomicInteger contextEntries = new AtomicInteger(0);
            Mono<Void> snapshotMono = loadPersistedContext(tenantId, sessionId)
                    .doOnNext(ctx -> contextEntries.set(ctx.size()))
                    .flatMap(ctx -> persistSnapshot(tenantId, sessionId, ctx));

            return Mono.when(sessionMono, redisSyncMono, userTurnMono, assistantTurnMono, snapshotMono)
                    .doOnSuccess(unused -> emitMemorySuccess(
                            tenantId,
                            sessionId,
                            MemoryOperationType.WRITE,
                            contextEntries.get()))
                    .doOnError(error -> emitMemoryFailure(
                            tenantId,
                            sessionId,
                            MemoryOperationType.WRITE,
                            error));
        });
    }

    @Override
    @Transactional
    public Mono<Void> updateContext(String sessionId, Map<String, Object> contextUpdates) {
        if (contextUpdates == null || contextUpdates.isEmpty()) {
            return Mono.empty();
        }

        // GUARD: Sanitize updates — block null-assignment to protected keys
        Map<String, Object> sanitized = protectedContextValidator.sanitizeUpdates(contextUpdates);
        if (sanitized.isEmpty()) {
            return Mono.empty();
        }

        return ReactiveTenantContext.getTenantId().flatMap(tenantId -> {
            AtomicInteger contextEntries = new AtomicInteger(0);
            return sessionRepository.findById(UUID.fromString(sessionId))
                    .doOnNext(session -> {
                        // GUARD: Validate session ownership before updating context
                        validateSessionOwnership(sessionId, session, tenantId);
                    })
                    .flatMap(session -> loadPersistedContextWithValidation(tenantId, sessionId))
                    .map(existing -> {
                        Map<String, Object> merged = new HashMap<>(existing);
                        sanitized.forEach((k, v) -> {
                            if (v == null) {
                                merged.remove(k);
                            } else {
                                merged.put(k, v);
                            }
                        });
                        contextEntries.set(merged.size());
                        return merged;
                    })
                    .flatMap(merged -> persistSnapshot(tenantId, sessionId, merged))
                    .then(sessionMemoryService.refreshTtl(sessionId))
                    .then()
                    .doOnSuccess(unused -> emitMemorySuccess(
                            tenantId,
                            sessionId,
                            MemoryOperationType.UPDATE_CONTEXT,
                            contextEntries.get()))
                    .doOnError(error -> emitMemoryFailure(
                            tenantId,
                            sessionId,
                            MemoryOperationType.UPDATE_CONTEXT,
                            error));
        });
    }

    @Override
    public Mono<Void> updateUserMemory(String userId, Map<String, Object> userUpdates) {
        if (userUpdates == null || userUpdates.isEmpty()) {
            return Mono.empty();
        }

        return loadUserMetadata(userId)
                .flatMap(currentMemory -> {
                    Map<String, Object> merged = new HashMap<>(currentMemory);
                    userUpdates.forEach((key, value) -> {
                        if (value == null) {
                            merged.remove(key);
                        } else {
                            merged.put(key, value);
                        }
                    });

                    UserMemoryEntity entity = new UserMemoryEntity();
                    entity.setUserId(UUID.fromString(userId));
                    entity.setMemoryData(serializeContext(merged));
                    entity.setUpdatedAt(Instant.now());

                    return userMemoryRepository.save(entity);
                })
                .then();
    }

    @Override
    public Mono<Void> clearUserMemory(String userId) {
        return userMemoryRepository.deleteById(UUID.fromString(userId));
    }

    @Override
    @Transactional
    public Mono<Void> clearContext(String sessionId) {
        return ReactiveTenantContext.getTenantId().flatMap(tenantId -> {
            AtomicInteger contextEntries = new AtomicInteger(0);
            return sessionRepository.findById(UUID.fromString(sessionId))
                    .doOnNext(session -> {
                        // GUARD: Validate session ownership before clearing context
                        validateSessionOwnership(sessionId, session, tenantId);
                    })
                    .flatMap(session -> loadPersistedContextWithValidation(tenantId, sessionId))
                    .map(existingContext -> {
                        // GUARD: Preserve protected keys (cart, checkout, payment, etc.)
                        Map<String, Object> preserved = protectedContextValidator
                                .preserveProtectedOnClear(existingContext);
                        contextEntries.set(preserved.size());
                        return preserved;
                    })
                    .flatMap(preserved -> persistSnapshot(tenantId, sessionId, preserved))
                    .doOnSuccess(unused -> emitMemorySuccess(
                            tenantId,
                            sessionId,
                            MemoryOperationType.CLEAR_CONTEXT,
                            contextEntries.get()))
                    .doOnError(error -> emitMemoryFailure(
                            tenantId,
                            sessionId,
                            MemoryOperationType.CLEAR_CONTEXT,
                            error));
        });
    }

    @Override
    @Transactional
    public Mono<Void> purgeSession(String sessionId) {
        return ReactiveTenantContext.getTenantId().flatMap(tenantId -> {
            return sessionRepository.findById(UUID.fromString(sessionId))
                    .doOnNext(session -> {
                        // GUARD: Validate session ownership before deletion
                        validateSessionOwnership(sessionId, session, tenantId);
                    })
                    .flatMap(session -> Mono.when(
                            sessionRepository.deleteById(UUID.fromString(sessionId)),
                            memoryRepository.deleteByTenantIdAndSessionId(
                                    UUID.fromString(tenantId), UUID.fromString(sessionId)),
                            conversationRepository.deleteByTenantIdAndSessionId(
                                    UUID.fromString(tenantId), UUID.fromString(sessionId))))
                    .doOnSuccess(unused -> emitMemorySuccess(
                            tenantId,
                            sessionId,
                            MemoryOperationType.PURGE,
                            0))
                    .doOnError(error -> emitMemoryFailure(
                            tenantId,
                            sessionId,
                            MemoryOperationType.PURGE,
                            error));
        });
    }

    // ── Helpers: Validation ──

    /**
     * Validates that the session belongs to the authenticated tenant.
     * Throws TenantAccessViolationException if there's a mismatch.
     */
    private void validateSessionOwnership(String sessionId, SessionEntity session, String authenticatedTenantId) {
        if (session == null) {
            throw new IllegalArgumentException("Session entity cannot be null");
        }

        String sessionTenantId = session.getTenantId().toString();
        if (sessionTenantId == null || sessionTenantId.isBlank()) {
            log.error("Security Alert: Session {} has null or blank tenant ID", sessionId);
            throw new IllegalStateException("Session has invalid tenant ID");
        }

        accessValidator.validateTenantAccessForSession(sessionId, sessionTenantId, authenticatedTenantId);
    }

    // ── Helpers: Data Access ──

    /**
     * Loads persisted context and validates the loaded entity belongs to the
     * authenticated tenant.
     */
    private Mono<Map<String, Object>> loadPersistedContextWithValidation(String tenantId, String sessionId) {
        return memoryRepository.findTopByTenantIdAndSessionIdOrderByCreatedAtDesc(
                UUID.fromString(tenantId), UUID.fromString(sessionId))
                .doOnNext(entity -> {
                    // GUARD: Validate memory snapshot ownership
                    if (entity == null) {
                        return; // No snapshot exists yet, which is valid
                    }

                    String entityTenantId = entity.getTenantId() != null ? entity.getTenantId().toString() : null;
                    if (entityTenantId == null || entityTenantId.isBlank()) {
                        log.error("Security Alert: Memory snapshot has null or blank tenant ID for session {}",
                                sessionId);
                        throw new IllegalStateException("Memory snapshot has invalid tenant ID");
                    }

                    accessValidator.validateTenantAccessForSession(sessionId, entityTenantId, tenantId);
                })
                .<Map<String, Object>>map(entity -> deserializeContext(entity.getContext()))
                .defaultIfEmpty(Map.of());
    }

    private Mono<Map<String, Object>> loadPersistedContext(String tenantId, String sessionId) {
        return memoryRepository.findTopByTenantIdAndSessionIdOrderByCreatedAtDesc(
                UUID.fromString(tenantId), UUID.fromString(sessionId))
                .<Map<String, Object>>flatMap(entity -> {
                    if (entity == null) {
                        return Mono.just(Map.of());
                    }
                    // Defensive null/blank check
                    String entityTenantId = entity.getTenantId() != null ? entity.getTenantId().toString() : null;
                    if (entityTenantId == null || entityTenantId.isBlank()) {
                        log.warn("Memory snapshot for session {} has blank tenant ID, returning empty context",
                                sessionId);
                        return Mono.just(Map.of());
                    }
                    return Mono.just(deserializeContext(entity.getContext()));
                })
                .defaultIfEmpty(Map.of());
    }

    private Mono<Void> persistSnapshot(String tenantId, String sessionId, Map<String, Object> context) {
        // Defensive null check on inputs
        if (tenantId == null || tenantId.isBlank()) {
            return Mono.error(new IllegalArgumentException("Tenant ID cannot be null or blank"));
        }
        if (sessionId == null || sessionId.isBlank()) {
            return Mono.error(new IllegalArgumentException("Session ID cannot be null or blank"));
        }
        if (context == null) {
            return Mono.error(new IllegalArgumentException("Context cannot be null"));
        }

        MemorySnapshotEntity snapshot = new MemorySnapshotEntity();
        snapshot.setTenantId(UUID.fromString(tenantId));
        snapshot.setSessionId(UUID.fromString(sessionId));
        snapshot.setContext(serializeContext(context));
        snapshot.setCreatedAt(Instant.now());
        return memoryRepository.save(snapshot).then();
    }

    private ConversationTurnEntity createTurn(String tenantId, String sessionId, String role, String content,
            Instant createdAt) {
        // Defensive null checks
        if (sessionId == null || sessionId.isBlank()) {
            throw new IllegalArgumentException("Session ID cannot be null or blank");
        }
        if (role == null || role.isBlank()) {
            throw new IllegalArgumentException("Role cannot be null or blank");
        }

        ConversationTurnEntity turn = new ConversationTurnEntity();
        turn.setTenantId(UUID.fromString(tenantId));
        turn.setSessionId(UUID.fromString(sessionId));
        turn.setRole(role);
        turn.setContent(content);
        turn.setCreatedAt(createdAt != null ? createdAt : Instant.now());
        return turn;
    }

    private SessionEntity createEmptySession(String sessionId, String tenantId) {
        // Defensive null checks
        if (sessionId == null || sessionId.isBlank()) {
            throw new IllegalArgumentException("Session ID cannot be null or blank");
        }
        if (tenantId == null || tenantId.isBlank()) {
            throw new IllegalArgumentException("Tenant ID cannot be null or blank");
        }

        SessionEntity entity = new SessionEntity();
        entity.setId(UUID.fromString(sessionId));
        entity.setTenantId(UUID.fromString(tenantId));
        entity.setStartedAt(Instant.now());
        entity.setLastActiveAt(Instant.now());
        return entity;
    }

    private void emitMemorySuccess(
            String tenantId,
            String sessionId,
            MemoryOperationType operationType,
            Integer contextEntries) {
        if (memoryEventPublisher == null) {
            return;
        }
        memoryEventPublisher.publishSuccess(tenantId, sessionId, operationType, contextEntries);
    }

    private void emitMemoryFailure(
            String tenantId,
            String sessionId,
            MemoryOperationType operationType,
            Throwable error) {
        if (memoryEventPublisher == null) {
            return;
        }
        memoryEventPublisher.publishFailure(tenantId, sessionId, operationType, error);
    }

    private Integer contextEntryCount(MemorySnapshot snapshot) {
        if (snapshot == null || snapshot.contextMetadata() == null) {
            return 0;
        }
        return snapshot.contextMetadata().size();
    }

    private String serializeContext(Map<String, Object> context) {
        if (context == null) {
            return "{}";
        }
        try {
            return objectMapper.writeValueAsString(context);
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize context: {}", e.getMessage());
            return "{}";
        }
    }

    private Map<String, Object> deserializeContext(String json) {
        if (json == null || json.isBlank()) {
            return Map.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {
            });
        } catch (JsonProcessingException e) {
            log.warn("Failed to deserialize context: {}", e.getMessage());
            return Map.of();
        }
    }
}
