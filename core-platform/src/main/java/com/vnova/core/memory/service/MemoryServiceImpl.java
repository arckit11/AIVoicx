package com.vnova.core.memory.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vnova.contracts.memory.MemorySnapshot;
import com.vnova.core.memory.entity.ConversationTurnEntity;
import com.vnova.core.memory.entity.MemorySnapshotEntity;
import com.vnova.core.memory.entity.SessionEntity;
import com.vnova.core.memory.repository.ConversationRepository;
import com.vnova.core.memory.repository.MemoryRepository;
import com.vnova.core.memory.repository.SessionRepository;
import com.vnova.core.memory.strategy.ContextTruncationStrategy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Reactive implementation of MemoryService using R2DBC.
 */
@Service
public class MemoryServiceImpl implements MemoryService {

    private static final Logger log = LoggerFactory.getLogger(MemoryServiceImpl.class);

    private final ConversationRepository conversationRepository;
    private final SessionRepository sessionRepository;
    private final MemoryRepository memoryRepository;
    private final MemoryAssembler memoryAssembler;
    private final ContextTruncationStrategy truncationStrategy;
    private final int maxTurns;
    private final ObjectMapper objectMapper;

    public MemoryServiceImpl(ConversationRepository conversationRepository,
            SessionRepository sessionRepository,
            MemoryRepository memoryRepository,
            MemoryAssembler memoryAssembler,
            ContextTruncationStrategy truncationStrategy,
            @Value("${memory.maxTurns:20}") int maxTurns) {
        this.conversationRepository = conversationRepository;
        this.sessionRepository = sessionRepository;
        this.memoryRepository = memoryRepository;
        this.memoryAssembler = memoryAssembler;
        this.truncationStrategy = truncationStrategy;
        this.maxTurns = maxTurns;
        this.objectMapper = new ObjectMapper();
    }

    @Override
    public Mono<MemorySnapshot> loadSnapshot(String sessionId) {
        return Mono.zip(
                conversationRepository.findBySessionIdOrderByCreatedAtAsc(sessionId).collectList(),
                sessionRepository.findBySessionId(sessionId).defaultIfEmpty(createEmptySession(sessionId)),
                loadPersistedContext(sessionId)).map(tuple -> {
                    MemorySnapshot snapshot = memoryAssembler.assemble(sessionId, tuple.getT1(), tuple.getT2(),
                            tuple.getT3());
                    return truncationStrategy.truncate(snapshot, maxTurns);
                });
    }

    @Override
    public Mono<Void> saveTurn(String sessionId, String userMessage, String assistantMessage) {
        return saveTurn(sessionId, userMessage, assistantMessage, null);
    }

    @Override
    @Transactional
    public Mono<Void> saveTurn(String sessionId, String userMessage, String assistantMessage, String tenantId) {
        Instant now = Instant.now();

        // 1. Upsert or touch session
        Mono<SessionEntity> sessionMono = sessionRepository.findBySessionId(sessionId)
                .map(session -> {
                    if (tenantId != null)
                        session.setTenantId(tenantId);
                    session.setLastActiveAt(now);
                    return session;
                })
                .switchIfEmpty(Mono.defer(() -> {
                    SessionEntity newSession = new SessionEntity();
                    newSession.setSessionId(sessionId);
                    newSession.setTenantId(tenantId != null ? tenantId : "DEFAULT");
                    newSession.setStartedAt(now);
                    newSession.setLastActiveAt(now);
                    return Mono.just(newSession);
                }))
                .flatMap(sessionRepository::save);

        // 2. Save turns
        Mono<ConversationTurnEntity> userTurnMono = conversationRepository
                .save(createTurn(sessionId, "user", userMessage, now));
        Mono<ConversationTurnEntity> assistantTurnMono = conversationRepository
                .save(createTurn(sessionId, "assistant", assistantMessage, now.plusMillis(1)));

        // 3. Snapshot (carry forward context)
        Mono<Void> snapshotMono = loadPersistedContext(sessionId)
                .flatMap(ctx -> persistSnapshot(sessionId, ctx));

        return Mono.when(sessionMono, userTurnMono, assistantTurnMono, snapshotMono);
    }

    @Override
    @Transactional
    public Mono<Void> updateContext(String sessionId, Map<String, Object> contextUpdates) {
        if (contextUpdates == null || contextUpdates.isEmpty()) {
            return Mono.empty();
        }

        return loadPersistedContext(sessionId)
                .map(existing -> {
                    Map<String, Object> merged = new HashMap<>(existing);
                    contextUpdates.forEach((k, v) -> {
                        if (v == null)
                            merged.remove(k);
                        else
                            merged.put(k, v);
                    });
                    return merged;
                })
                .flatMap(merged -> persistSnapshot(sessionId, merged));
    }

    @Override
    @Transactional
    public Mono<Void> clearContext(String sessionId) {
        return persistSnapshot(sessionId, Map.of());
    }

    @Override
    @Transactional
    public Mono<Void> purgeSession(String sessionId) {
        log.info("Purging session data for sessionId: {}", sessionId);
        return Mono.when(
                sessionRepository.deleteBySessionId(sessionId),
                memoryRepository.deleteBySessionId(sessionId),
                conversationRepository.deleteBySessionId(sessionId));
    }

    // ── Helpers ──

    private Mono<Map<String, Object>> loadPersistedContext(String sessionId) {
        return memoryRepository.findTopBySessionIdOrderByCreatedAtDesc(sessionId)
                .map(entity -> deserializeContext(entity.getContextJson()))
                .defaultIfEmpty(Map.of());
    }

    private Mono<Void> persistSnapshot(String sessionId, Map<String, Object> context) {
        MemorySnapshotEntity snapshot = new MemorySnapshotEntity();
        snapshot.setSnapshotId(UUID.randomUUID().toString());
        snapshot.setSessionId(sessionId);
        snapshot.setContextJson(serializeContext(context));
        snapshot.setCreatedAt(Instant.now());
        return memoryRepository.save(snapshot).then();
    }

    private ConversationTurnEntity createTurn(String sessionId, String role, String content, Instant createdAt) {
        ConversationTurnEntity turn = new ConversationTurnEntity();
        turn.setTurnId(UUID.randomUUID().toString());
        turn.setSessionId(sessionId);
        turn.setRole(role);
        turn.setContent(content);
        turn.setCreatedAt(createdAt);
        return turn;
    }

    private SessionEntity createEmptySession(String sessionId) {
        SessionEntity entity = new SessionEntity();
        entity.setSessionId(sessionId);
        entity.setStartedAt(Instant.now());
        entity.setLastActiveAt(Instant.now());
        return entity;
    }

    private String serializeContext(Map<String, Object> context) {
        try {
            return objectMapper.writeValueAsString(context);
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize context for session {}", e.getMessage());
            return "{}";
        }
    }

    private Map<String, Object> deserializeContext(String json) {
        if (json == null || json.isBlank())
            return Map.of();
        try {
            return objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {
            });
        } catch (JsonProcessingException e) {
            log.warn("Failed to deserialize context: {}", e.getMessage());
            return Map.of();
        }
    }
}
