package com.vnova.core.memory.service;

import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.vnova.contracts.memory.MemorySnapshot;
import com.vnova.contracts.memory.SessionContext;
import com.vnova.core.authorization.ReactiveTenantContext;
import com.vnova.core.context.TenantContextHolder;
import com.vnova.core.exception.MissingTenantContextException;
import com.vnova.core.exception.SessionExpiredException;
import com.vnova.core.memory.entity.SessionEntity;
import com.vnova.core.memory.guard.MemoryAccessValidator;
import com.vnova.core.memory.repository.ConversationRepository;
import com.vnova.core.memory.repository.SessionRepository;

import reactor.core.publisher.Mono;

@Service
public class DefaultMemoryService implements MemoryService {

    private final MemoryAccessValidator accessValidator;
    private final SessionRepository sessionRepository;
    private final ConversationRepository conversationRepository;
    private final Clock clock;

    @Autowired
    public DefaultMemoryService(
            MemoryAccessValidator accessValidator,
            SessionRepository sessionRepository,
            ConversationRepository conversationRepository) {
        this(accessValidator, sessionRepository, conversationRepository, Clock.systemUTC());
    }

    DefaultMemoryService(
            MemoryAccessValidator accessValidator,
            SessionRepository sessionRepository,
            ConversationRepository conversationRepository,
            Clock clock) {
        this.accessValidator = accessValidator;
        this.sessionRepository = sessionRepository;
        this.conversationRepository = conversationRepository;
        this.clock = clock;
    }

    @Override
    public Mono<MemorySnapshot> loadSnapshot(String sessionId) {
        UUID sessionUuid = parseSessionId(sessionId);

        return sessionRepository.findById(sessionUuid)
                .switchIfEmpty(Mono.error(new SessionExpiredException(sessionId)))
                .flatMap(session -> validateTenantAccessIfPresent(sessionId, session).thenReturn(session))
                .flatMap(session -> {
                    if (session.getTenantId() == null) {
                        return Mono.error(new IllegalStateException("Session is missing tenantId: " + sessionId));
                    }
                    return conversationRepository
                        .findByTenantIdAndSessionIdOrderByCreatedAtAsc(session.getTenantId(), sessionUuid)
                        .map(turn -> new MemorySnapshot.TurnSummary(
                                turn.getRole(),
                                turn.getTurnType(),
                                turn.getContent(),
                                turn.getCreatedAt()))
                        .collectList()
                        .map(turns -> MemorySnapshot.of(
                                sessionId,
                                turns,
                                Map.of(),
                                SessionContext.of(
                                        sessionId,
                                        null,
                                        session.getTenantId().toString(),
                                        session.getCreatedAt(),
                                        turns.size()),
                                Instant.now(clock)));
                });
    }

    @Override
    public Mono<Void> purgeSession(String sessionId) {
        UUID sessionUuid = parseSessionId(sessionId);

        return sessionRepository.findById(sessionUuid)
                .flatMap(session -> {
                    if (session.getTenantId() == null) {
                        return Mono.error(new IllegalStateException("Session is missing tenantId: " + sessionId));
                    }
                    return validateTenantAccessIfPresent(sessionId, session)
                            .then(conversationRepository.deleteByTenantIdAndSessionId(session.getTenantId(), sessionUuid))
                            .then(sessionRepository.deleteById(sessionUuid));
                })
                .then();
    }

    @Override
    public Mono<Void> appendTurn(String sessionId, com.vnova.core.memory.dto.AppendTurnRequest request) {
        UUID sessionUuid = parseSessionId(sessionId);

        return sessionRepository.findById(sessionUuid)
                .switchIfEmpty(Mono.error(new SessionExpiredException(sessionId)))
                .flatMap(session -> {
                    if (session.getTenantId() == null) {
                        return Mono.error(new IllegalStateException("Session is missing tenantId: " + sessionId));
                    }
                    return validateTenantAccessIfPresent(sessionId, session)
                            .then(Mono.fromCallable(() -> {
                                com.vnova.core.memory.entity.ConversationTurnEntity turn = new com.vnova.core.memory.entity.ConversationTurnEntity();
                                turn.setId(UUID.randomUUID());
                                turn.setTenantId(session.getTenantId());
                                turn.setSessionId(sessionUuid);
                                turn.setRole(request.role());
                                turn.setTurnType(request.turnType());
                                turn.setContent(request.content());
                                turn.setMetadata(request.metadata());
                                turn.setCreatedAt(Instant.now(clock));
                                return turn;
                            }))
                            .flatMap(conversationRepository::save);
                })
                .then();
    }

    private Mono<Void> validateTenantAccessIfPresent(String sessionId, SessionEntity session) {
        if (session == null || session.getTenantId() == null) {
            return Mono.empty();
        }

        return resolveAuthenticatedTenantIdOptional()
                .doOnNext(authenticatedTenantId -> accessValidator.validateTenantAccessForSession(
                        sessionId,
                        session.getTenantId().toString(),
                        authenticatedTenantId))
                .then();
    }

    private Mono<String> resolveAuthenticatedTenantIdOptional() {
        Mono<String> reactiveTenant = ReactiveTenantContext.getTenantId()
                .onErrorResume(e -> Mono.empty());

        Mono<String> threadLocalTenant = Mono.fromCallable(TenantContextHolder::getTenantId)
                .onErrorResume(MissingTenantContextException.class, e -> Mono.empty());

        return reactiveTenant.switchIfEmpty(threadLocalTenant);
    }

    private static UUID parseSessionId(String sessionId) {
        try {
            return UUID.fromString(sessionId);
        } catch (Exception ex) {
            throw new IllegalArgumentException("Invalid sessionId (expected UUID): " + sessionId, ex);
        }
    }
}
