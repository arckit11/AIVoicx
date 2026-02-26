package com.vnova.core.memory.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vnova.contracts.memory.MemorySnapshot;
import com.vnova.core.memory.entity.ConversationTurnEntity;
import com.vnova.core.memory.entity.MemorySnapshotEntity;
import com.vnova.core.memory.entity.SessionEntity;
import com.vnova.core.memory.entity.UserMemoryEntity;
import com.vnova.core.memory.repository.ConversationRepository;
import com.vnova.core.memory.repository.MemoryRepository;
import com.vnova.core.memory.repository.SessionRepository;
import com.vnova.core.memory.repository.UserMemoryRepository;
import com.vnova.core.memory.strategy.ContextTruncationStrategy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Default implementation of MemoryService backed by the conversation,
 * session, and snapshot repositories.
 * Applies a context truncation strategy to keep memory within LLM token limits.
 */
@Service
public class MemoryServiceImpl implements MemoryService {

    private static final Logger log = LoggerFactory.getLogger(MemoryServiceImpl.class);

    private final ConversationRepository conversationRepository;
    private final SessionRepository sessionRepository;
    private final MemoryRepository memoryRepository;
    private final UserMemoryRepository userMemoryRepository;
    private final MemoryAssembler memoryAssembler;
    private final ContextTruncationStrategy truncationStrategy;
    private final int maxTurns;
    private final ObjectMapper objectMapper;

    public MemoryServiceImpl(ConversationRepository conversationRepository,
            SessionRepository sessionRepository,
            MemoryRepository memoryRepository,
            UserMemoryRepository userMemoryRepository,
            MemoryAssembler memoryAssembler,
            ContextTruncationStrategy truncationStrategy,
            @Value("${memory.maxTurns:20}") int maxTurns) {
        this.conversationRepository = conversationRepository;
        this.sessionRepository = sessionRepository;
        this.memoryRepository = memoryRepository;
        this.userMemoryRepository = userMemoryRepository;
        this.memoryAssembler = memoryAssembler;
        this.truncationStrategy = truncationStrategy;
        this.maxTurns = maxTurns;
        this.objectMapper = new ObjectMapper();
    }

    @Override
    public MemorySnapshot loadSnapshot(String sessionId) {
        List<ConversationTurnEntity> turns = conversationRepository
                .findBySessionIdOrderByCreatedAtAscTurnNumberAsc(sessionId);

        // Enrich with session data if available
        SessionEntity session = sessionRepository.findBySessionId(sessionId).orElse(null);

        // Load persisted context from the latest snapshot (session-level)
        Map<String, Object> persistedContext = loadPersistedContext(sessionId);

        // Load persistent user-level context if userId is known
        Map<String, Object> userMetadata = Map.of();
        if (session != null && session.getUserId() != null) {
            userMetadata = loadUserMetadata(session.getUserId());
        }

        MemorySnapshot snapshot = memoryAssembler.assemble(sessionId, turns, session, persistedContext, userMetadata);

        return truncationStrategy.truncate(snapshot, maxTurns);
    }

    @Override
    public void saveTurn(String sessionId, String userMessage, String assistantMessage) {
        saveTurn(sessionId, userMessage, assistantMessage, null);
    }

    @Override
    public void saveTurn(String sessionId, String userMessage, String assistantMessage, String tenantId) {
        // 1. Upsert session — find or create, set tenant, then touch lastActiveAt
        SessionEntity session = sessionRepository.findBySessionId(sessionId)
                .orElseGet(() -> {
                    SessionEntity newSession = new SessionEntity();
                    newSession.setSessionId(sessionId);
                    newSession.setTenantId("default-tenant"); // Fallback for legacy calls
                    return newSession;
                });
        if (tenantId != null) {
            session.setTenantId(tenantId);
        }
        session.setLastActiveAt(java.time.Instant.now());
        sessionRepository.save(session);

        // 2. Calculate the next turn number
        int nextTurn = conversationRepository.findMaxTurnNumberBySessionId(sessionId)
                .orElse(0) + 1;

        // 3. Save conversation turns with sequential turn numbers
        ConversationTurnEntity userTurn = new ConversationTurnEntity();
        userTurn.setSessionId(sessionId);
        userTurn.setRole("user");
        userTurn.setContent(userMessage);
        userTurn.setTurnNumber(nextTurn);
        conversationRepository.save(userTurn);

        ConversationTurnEntity assistantTurn = new ConversationTurnEntity();
        assistantTurn.setSessionId(sessionId);
        assistantTurn.setRole("assistant");
        assistantTurn.setContent(assistantMessage);
        assistantTurn.setTurnNumber(nextTurn + 1);
        conversationRepository.save(assistantTurn);

        // 4. Persist a snapshot — carry forward existing context
        Map<String, Object> existingContext = loadPersistedContext(sessionId);
        MemorySnapshotEntity snapshotEntity = new MemorySnapshotEntity();
        snapshotEntity.setSessionId(sessionId);
        snapshotEntity.setContextJson(serializeContext(existingContext));
        memoryRepository.save(snapshotEntity);
    }

    @Override
    public void updateUserMemory(String userId, Map<String, Object> userUpdates) {
        if (userUpdates == null || userUpdates.isEmpty()) {
            return;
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
        userMemoryRepository.save(entity);
    }

    @Override
    @SuppressWarnings("null")
    public void clearUserMemory(String userId) {
        userMemoryRepository.deleteById(userId);
    }

    @Override
    public void updateContext(String sessionId, Map<String, Object> contextUpdates) {
        if (contextUpdates == null || contextUpdates.isEmpty()) {
            return;
        }

        Map<String, Object> merged = new HashMap<>(loadPersistedContext(sessionId));
        contextUpdates.forEach((key, value) -> {
            if (value == null) {
                merged.remove(key);
            } else {
                merged.put(key, value);
            }
        });

        persistSnapshot(sessionId, merged);
    }

    @Override
    public void clearContext(String sessionId) {
        // Purge all metadata context by persisting an empty map
        persistSnapshot(sessionId, Map.of());
    }

    private Map<String, Object> loadUserMetadata(String userId) {
        return userMemoryRepository.findById(userId)
                .map(entity -> deserializeContext(entity.getMemoryJson()))
                .orElse(Map.of());
    }

    @Override
    @Transactional
    public void purgeSession(String sessionId) {
        log.info("Purging session data for sessionId: {}", sessionId);
        sessionRepository.deleteBySessionId(sessionId);
        memoryRepository.deleteBySessionId(sessionId);
        conversationRepository.deleteBySessionId(sessionId);
    }

    private void persistSnapshot(String sessionId, Map<String, Object> context) {
        MemorySnapshotEntity snapshot = new MemorySnapshotEntity();
        snapshot.setSessionId(sessionId);
        snapshot.setContextJson(serializeContext(context));
        memoryRepository.save(snapshot);
    }

    // ── Helpers ──

    private Map<String, Object> loadPersistedContext(String sessionId) {
        return memoryRepository.findTopBySessionIdOrderByCreatedAtDesc(sessionId)
                .map(entity -> deserializeContext(entity.getContextJson()))
                .orElse(Map.of());
    }

    private String serializeContext(Map<String, Object> context) {
        try {
            return objectMapper.writeValueAsString(context);
        } catch (JsonProcessingException e) {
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
            return Map.of();
        }
    }
}
