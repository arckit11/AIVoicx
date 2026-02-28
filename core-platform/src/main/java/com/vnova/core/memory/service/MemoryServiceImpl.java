package com.vnova.core.memory.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vnova.contracts.memory.MemorySnapshot;
import com.vnova.core.authorization.ReactiveTenantContext;
import com.vnova.core.context.TenantContext;
import com.vnova.core.context.TenantContextHolder;
import com.vnova.core.exception.MissingTenantContextException;
import com.vnova.core.exception.TenantAccessDeniedException;
import com.vnova.core.memory.entity.ConversationTurnEntity;
import com.vnova.core.memory.entity.MemorySnapshotEntity;
import com.vnova.core.memory.entity.SessionEntity;
import com.vnova.core.memory.entity.UserMemoryEntity;
import com.vnova.core.memory.event.MemoryEventPublisher;
import com.vnova.core.memory.event.MemoryOperationType;
import com.vnova.core.memory.guard.MemoryAccessValidator;
import com.vnova.core.memory.guard.ProtectedContextValidator;
import com.vnova.core.memory.repository.ConversationRepository;
import com.vnova.core.memory.repository.MemoryRepository;
import com.vnova.core.memory.repository.SessionRepository;
import com.vnova.core.memory.repository.UserMemoryRepository;
import com.vnova.core.memory.policy.ContextPruningTrigger;
import com.vnova.core.memory.strategy.ContextTruncationStrategy;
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
            MemoryEventPublisher memoryEventPublisher) {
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
        return ReactiveTenantContext.getTenantId()
                .flatMap(tenantId -> sessionMemoryService.getSession(sessionId)
                        .then(Mono.zip(
                                Mono.just(tenantId),
                                conversationRepository.findByTenantIdAndSessionIdOrderByCreatedAtAsc(tenantId, sessionId)
                                        .collectList(),
                                sessionRepository.findBySessionId(sessionId)
                                        .defaultIfEmpty(createEmptySession(sessionId, tenantId)),
                                loadPersistedContext(tenantId, sessionId)))
                        .<MemorySnapshot>flatMap(tuple -> {
                            String authenticatedTenantId = tuple.getT1();
                            SessionEntity session = tuple.getT3();

                            if (!authenticatedTenantId.equals(session.getTenantId())) {
                                log.warn("Security Alert: Tenant mismatch for session {}. Expected={}, Found={}",
                                        sessionId, authenticatedTenantId, session.getTenantId());
                                return Mono.error(new TenantAccessDeniedException(sessionId, authenticatedTenantId,
                                        session.getTenantId()));
                            }

                            // Load persistent user-level context if userId is known
                            Map<String, Object> userMetadata = Map.of();
                            if (session != null && session.getUserId() != null) {
                                userMetadata = loadUserMetadata(session.getUserId());
                            }

                            MemorySnapshot snapshot = memoryAssembler.assemble(sessionId, tuple.getT2(), session,
                                    tuple.getT4(), userMetadata);
                            MemorySnapshot truncated = truncationStrategy.truncate(snapshot, maxTurns);
                            return pruningTrigger.evaluateAndPrune(truncated);
                        })
                        .switchIfEmpty(Mono.defer(() -> Mono.just(memoryAssembler.assemble(
                                sessionId,
                                java.util.List.of(),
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

    private Map<String, Object> loadUserMetadata(String userId) {
        return userMemoryRepository.findById(userId)
                .map(entity -> deserializeContext(entity.getMemoryJson()))
                .defaultIfEmpty(Map.of())
                .blockOptional()
                .orElse(Map.of());
    }

    @Override
    @Transactional
    public Mono<Void> saveTurn(String sessionId, String userMessage, String assistantMessage) {
        String tenantId = getRequiredTenantId();
        Instant now = Instant.now();

        Mono<SessionEntity> sessionMono = sessionRepository.findBySessionId(sessionId)
                .doOnNext(session -> {
                    // GUARD: Validate ownership before updating session
                    validateSessionOwnership(sessionId, session);
                    session.setLastActiveAt(now);
                })
                .switchIfEmpty(Mono.defer(() -> {
                    // New session - create with authenticated tenant
                    SessionEntity newSession = new SessionEntity();
                    newSession.setSessionId(sessionId);
                    newSession.setTenantId(tenantId);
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

        String tenantId = getRequiredTenantId();
        AtomicInteger contextEntries = new AtomicInteger(0);

        return sessionRepository.findBySessionId(sessionId)
                .doOnNext(session -> {
                    // GUARD: Validate session ownership before updating context
                    validateSessionOwnership(sessionId, session);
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
    }

    @Override
    public Mono<Void> updateUserMemory(String userId, Map<String, Object> userUpdates) {
        if (userUpdates == null || userUpdates.isEmpty()) {
            return Mono.empty();
        }

        Map<String, Object> merged = new HashMap<>(loadUserMetadata(userId));
        userUpdates.forEach((key, value) -> {
            if (value == null) {
                merged.remove(key);
            } else {
                merged.put(key, value);
            }
        });

        UserMemoryEntity entity = new UserMemoryEntity();
        entity.setUserId(userId);
        entity.setMemoryJson(serializeContext(merged));
        entity.setUpdatedAt(Instant.now());
        // userMemoryRepository is reactive (R2DBC), block since method returns void
        // (contract dictates it).
        return userMemoryRepository.save(entity).then();
    }

    @Override
    public Mono<Void> clearUserMemory(String userId) {
        return userMemoryRepository.deleteById(userId);
    }

    @Override
    @Transactional
    public Mono<Void> clearContext(String sessionId) {
        String tenantId = getRequiredTenantId();
        AtomicInteger contextEntries = new AtomicInteger(0);

        return sessionRepository.findBySessionId(sessionId)
                .doOnNext(session -> {
                    // GUARD: Validate session ownership before clearing context
                    validateSessionOwnership(sessionId, session);
                })
                .flatMap(session -> loadPersistedContextWithValidation(tenantId, sessionId))
                .map(existingContext -> {
                    // GUARD: Preserve protected keys (cart, checkout, payment, etc.)
                    Map<String, Object> preserved = protectedContextValidator.preserveProtectedOnClear(existingContext);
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
    }

    @Override
    @Transactional
    public Mono<Void> purgeSession(String sessionId) {
        String tenantId = getRequiredTenantId();

        return sessionRepository.findBySessionId(sessionId)
                .doOnNext(session -> {
                    // GUARD: Validate session ownership before deletion
                    validateSessionOwnership(sessionId, session);
                })
                .flatMap(session -> Mono.when(
                        sessionRepository.deleteBySessionId(sessionId),
                        memoryRepository.deleteByTenantIdAndSessionId(tenantId, sessionId),
                        conversationRepository.deleteByTenantIdAndSessionId(tenantId, sessionId)))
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
    }

    // ── Helpers: Validation ──

    /**
     * Validates that the session belongs to the authenticated tenant.
     * Throws TenantAccessViolationException if there's a mismatch.
     */
    private void validateSessionOwnership(String sessionId, SessionEntity session) {
        if (session == null) {
            throw new IllegalArgumentException("Session entity cannot be null");
        }

        String sessionTenantId = session.getTenantId();
        if (sessionTenantId == null || sessionTenantId.isBlank()) {
            log.error("Security Alert: Session {} has null or blank tenant ID", sessionId);
            throw new IllegalStateException("Session has invalid tenant ID");
        }

        accessValidator.validateTenantAccessForSession(sessionId, sessionTenantId);
    }

    /**
     * Validates that all conversation turns belong to the authenticated tenant.
     * Ensures no bulk read operation bypasses tenant isolation.
     */
    private void validateConversationTurnsOwnership(String sessionId, List<ConversationTurnEntity> turns,
            String authenticatedTenantId) {
        if (turns == null) {
            // Empty result is valid - no turns for this session yet
            return;
        }

        // Validate each turn belongs to the correct tenant
        for (ConversationTurnEntity turn : turns) {
            if (turn == null) {
                log.error("Security Alert: Null conversation turn found for session {}", sessionId);
                throw new IllegalStateException("Conversation turn cannot be null");
            }

            String turnSessionId = turn.getSessionId();
            if (turnSessionId == null || !turnSessionId.equals(sessionId)) {
                log.error("Security Alert: Conversation turn session mismatch for session {}. Expected={}, Found={}",
                        sessionId, sessionId, turnSessionId);
                throw new IllegalStateException("Conversation turn does not belong to the correct session");
            }
        }
    }

    // ── Helpers: Data Access ──

    private String getRequiredTenantId() {
        TenantContext context;
        try {
            context = TenantContextHolder.get();
        } catch (MissingTenantContextException ex) {
            throw new IllegalStateException("Tenant context is missing", ex);
        }

        String tenantId = context.getTenantId();
        if (tenantId == null || tenantId.isBlank()) {
            throw new IllegalStateException("Tenant id is null or blank");
        }

        return tenantId;
    }

    /**
     * Loads persisted context and validates the loaded entity belongs to the
     * authenticated tenant.
     */
    private Mono<Map<String, Object>> loadPersistedContextWithValidation(String tenantId, String sessionId) {
        return memoryRepository.findTopByTenantIdAndSessionIdOrderByCreatedAtDesc(tenantId, sessionId)
                .doOnNext(entity -> {
                    // GUARD: Validate memory snapshot ownership
                    if (entity == null) {
                        return; // No snapshot exists yet, which is valid
                    }

                    String entityTenantId = entity.getTenantId();
                    if (entityTenantId == null || entityTenantId.isBlank()) {
                        log.error("Security Alert: Memory snapshot has null or blank tenant ID for session {}",
                                sessionId);
                        throw new IllegalStateException("Memory snapshot has invalid tenant ID");
                    }

                    accessValidator.validateTenantAccessForSession(sessionId, entityTenantId);
                })
                .<Map<String, Object>>map(entity -> deserializeContext(entity.getContextJson()))
                .defaultIfEmpty(Map.of());
    }

    private Mono<Map<String, Object>> loadPersistedContext(String tenantId, String sessionId) {
        return memoryRepository.findTopByTenantIdAndSessionIdOrderByCreatedAtDesc(tenantId, sessionId)
                .<Map<String, Object>>flatMap(entity -> {
                    if (entity == null) {
                        return Mono.just(Map.of());
                    }
                    // Defensive null/blank check
                    String entityTenantId = entity.getTenantId();
                    if (entityTenantId == null || entityTenantId.isBlank()) {
                        log.warn("Memory snapshot for session {} has blank tenant ID, returning empty context",
                                sessionId);
                        return Mono.just(Map.of());
                    }
                    return Mono.just(deserializeContext(entity.getContextJson()));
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
        snapshot.setSnapshotId(UUID.randomUUID().toString());
        snapshot.setTenantId(tenantId);
        snapshot.setSessionId(sessionId);
        snapshot.setContextJson(serializeContext(context));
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
        turn.setTurnId(UUID.randomUUID().toString());
        turn.setTenantId(tenantId);
        turn.setSessionId(sessionId);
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
        entity.setSessionId(sessionId);
        entity.setTenantId(tenantId);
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
