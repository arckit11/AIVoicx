package com.vnova.core.memory.service;

import com.vnova.contracts.memory.MemorySnapshot;
import com.vnova.contracts.memory.SessionContext;
import com.vnova.core.memory.entity.ConversationTurnEntity;
import com.vnova.core.memory.entity.SessionEntity;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Assembles a MemorySnapshot from raw conversation turn entities.
 * Populates the SessionContext so downstream modules know who/what
 * this session is.
 */
@Component
public class MemoryAssembler {

        /**
         * Assembles a snapshot without session entity data or persisted context.
         */
        public MemorySnapshot assemble(String sessionId, List<ConversationTurnEntity> turns) {
                return assemble(sessionId, turns, null, Map.of(), Map.of());
        }

        /**
         * Assembles a snapshot with session entity data but no persisted context.
         */
        public MemorySnapshot assemble(String sessionId, List<ConversationTurnEntity> turns,
                        SessionEntity sessionEntity) {
                return assemble(sessionId, turns, sessionEntity, Map.of(), Map.of());
        }

        /**
         * Assembles a snapshot enriched with session entity data and persisted context.
         * If a SessionEntity is provided, userId and tenantId are populated
         * from the persisted session. The contextMetadata is populated from
         * the persisted context map.
         */
        public MemorySnapshot assemble(String sessionId, List<ConversationTurnEntity> turns,
                        SessionEntity sessionEntity, Map<String, Object> persistedContext,
                        Map<String, Object> userMetadata) {
                List<MemorySnapshot.TurnSummary> summaries = turns.stream()
                                .map(t -> new MemorySnapshot.TurnSummary(
                                                t.getRole(),
                                                t.getTurnType(),
                                                t.getContent(),
                                                t.getCreatedAt()))
                                .collect(java.util.stream.Collectors.toList());

                SessionContext context = buildSessionContext(sessionId, turns, sessionEntity);

                Map<String, Object> contextMetadata = persistedContext != null ? persistedContext : Map.of();
                Map<String, Object> resultUserMetadata = userMetadata != null ? userMetadata : Map.of();

                return new MemorySnapshot(sessionId, summaries, contextMetadata, resultUserMetadata, null, context);
        }

        private SessionContext buildSessionContext(String sessionId,
                        List<ConversationTurnEntity> turns,
                        SessionEntity sessionEntity) {
                Instant sessionStartedAt;
                String userId = null;
                String tenantId = null;

                if (sessionEntity != null) {
                        sessionStartedAt = sessionEntity.getStartedAt();
                        userId = sessionEntity.getUserId() != null ? sessionEntity.getUserId().toString() : null;
                        tenantId = sessionEntity.getTenantId() != null ? sessionEntity.getTenantId().toString() : null;
                } else {
                        sessionStartedAt = turns.isEmpty() ? Instant.now() : turns.get(0).getCreatedAt();
                }

                return SessionContext.of(
                                sessionId,
                                userId,
                                tenantId,
                                sessionStartedAt,
                                turns.size());
        }
}
