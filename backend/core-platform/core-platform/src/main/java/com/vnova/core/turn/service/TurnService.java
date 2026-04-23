package com.vnova.core.turn.service;

import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vnova.core.events.EventPublisher;
import com.vnova.core.events.TurnRequestedEvent;
import com.vnova.core.exception.BadRequestException;
import com.vnova.core.memory.entity.LegacyUserEntity;
import com.vnova.core.memory.entity.SessionEntity;
import com.vnova.core.memory.repository.LegacyUserRepository;
import com.vnova.core.memory.repository.SessionRepository;
import com.vnova.core.session.repository.ConversationSessionRepository;
import com.vnova.core.turn.dto.CreateTurnRequest;
import com.vnova.core.turn.dto.InputType;
import com.vnova.core.turn.dto.ProcessingState;
import com.vnova.core.turn.dto.TurnMetadata;
import com.vnova.core.turn.dto.TurnResponse;
import com.vnova.core.turn.dto.TurnStreamEvent;
import com.vnova.core.turn.entity.TurnEntity;
import com.vnova.core.turn.exception.SessionNotFoundException;
import com.vnova.core.turn.exception.TurnNotFoundException;
import com.vnova.core.turn.repository.TurnRepository;

import io.r2dbc.postgresql.codec.Json;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Service
public class TurnService {

    private static final Logger log = LoggerFactory.getLogger(TurnService.class);

    private final TurnRepository turnRepository;
    private final ConversationSessionRepository sessionRepository;
    private final SessionRepository legacySessionRepository;
    private final LegacyUserRepository legacyUserRepository;
    private final ObjectMapper objectMapper;
    private final EventPublisher eventPublisher;
    private final QueueService queueService;

    public TurnService(
            TurnRepository turnRepository,
            ConversationSessionRepository sessionRepository,
            SessionRepository legacySessionRepository,
            LegacyUserRepository legacyUserRepository,
            ObjectMapper objectMapper,
            EventPublisher eventPublisher,
            QueueService queueService) {
        this.turnRepository = turnRepository;
        this.sessionRepository = sessionRepository;
        this.legacySessionRepository = legacySessionRepository;
        this.legacyUserRepository = legacyUserRepository;
        this.objectMapper = objectMapper;
        this.eventPublisher = eventPublisher;
        this.queueService = queueService;
    }

    public Mono<TurnResponse> processTurn(CreateTurnRequest request, UUID correlationId) {
        try {
            validateRequest(request);
        } catch (IllegalArgumentException | BadRequestException e) {
            return Mono.error(e);
        }

        UUID sessionId;
        try {
            sessionId = UUID.fromString(request.sessionId());
        } catch (IllegalArgumentException e) {
            return Mono.error(new BadRequestException(
                    "INVALID_SESSION_ID",
                    String.format("session_id '%s' is not a valid UUID", request.sessionId())));
        }

        UUID turnId = UUID.randomUUID();
        log.info("Turn processing initiated | turn_id={} | session_id={} | correlation_id={}",
                turnId, sessionId, correlationId);

        return createTurnInternal(
                sessionId,
                correlationId,
                turnId,
                request.inputType(),
                request.inputContent(),
                request.metadata())
                .flatMap(createdTurn -> {
                    try {
                        eventPublisher.publish(new TurnRequestedEvent(
                                createdTurn.turnId().toString(),
                                createdTurn.sessionId().toString(),
                                correlationId != null ? correlationId.toString() : null));
                    } catch (Exception e) {
                        log.warn("Turn event publish failed | turn_id={} | error={}",
                                createdTurn.turnId(), e.getMessage());
                    }

                    try {
                        queueService.enqueueTurn(createdTurn.turnId());
                    } catch (Exception e) {
                        return Mono.error(new RuntimeException("Failed to queue turn: " + e.getMessage(), e));
                    }

                    return Mono.just(createdTurn);
                })
                .doOnError(error -> log.error(
                        "Turn processing failed in service layer [correlationId={}] | turn_id={} | error_type={} | error_msg={}",
                        correlationId, turnId, error.getClass().getSimpleName(), error.getMessage(), error));
    }

    private void validateRequest(CreateTurnRequest request) {
        if (request == null || request.sessionId() == null || request.inputType() == null) {
            throw new IllegalArgumentException("Turn request is missing required fields");
        }
        if (request.inputContent() == null || request.inputContent().isBlank()) {
            throw new IllegalArgumentException("Turn input_content must not be blank");
        }
        if (request.sessionId().isBlank()) {
            throw new BadRequestException("INVALID_SESSION_ID", "session_id cannot be blank");
        }
        try {
            UUID.fromString(request.sessionId());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException(
                    "INVALID_SESSION_ID",
                    String.format("session_id '%s' is not a valid UUID", request.sessionId()));
        }
    }

    public Mono<TurnResponse> createTurnInternal(
            UUID sessionId,
            UUID correlationId,
            UUID turnId,
            InputType inputType,
            String inputContent,
            TurnMetadata rawMetadata) {
        return createTurnInternal(sessionId, correlationId, turnId, inputType, inputContent, rawMetadata, null);
    }

    public Mono<TurnResponse> createTurnInternal(
            UUID sessionId,
            UUID correlationId,
            UUID turnId,
            InputType inputType,
            String inputContent,
            TurnMetadata rawMetadata,
            String responseAudioPath) {
        return turnRepository.countBySessionId(sessionId)
                .defaultIfEmpty(0L)
                .flatMap(existingTurnCount -> createTurnInternal(
                        sessionId,
                        correlationId,
                        turnId,
                        Math.toIntExact(existingTurnCount) + 1,
                        inputType,
                        inputContent,
                        rawMetadata,
                        responseAudioPath));
    }

    public Mono<TurnResponse> createTurnInternal(
            UUID sessionId,
            UUID correlationId,
            UUID turnId,
            int turnNumber,
            InputType inputType,
            String inputContent,
            TurnMetadata rawMetadata) {
        return createTurnInternal(sessionId, correlationId, turnId, turnNumber, inputType, inputContent, rawMetadata, null);
    }

    public Mono<TurnResponse> createTurnInternal(
            UUID sessionId,
            UUID correlationId,
            UUID turnId,
            int turnNumber,
            InputType inputType,
            String inputContent,
            TurnMetadata rawMetadata,
            String responseAudioPath) {
        OffsetDateTime timestamp = OffsetDateTime.now();

        return sessionRepository.findById(sessionId)
                .switchIfEmpty(Mono.error(new SessionNotFoundException("Session does not exist")))
                .flatMap(session -> ensureLegacySessionExists(session).thenReturn(session))
                .flatMap(session -> {
                    if (session.getTenantId() == null) {
                        return Mono.error(new IllegalStateException("Session missing tenant_id"));
                    }

                    Json metadataJson = null;
                    if (rawMetadata != null) {
                        try {
                            metadataJson = Json.of(objectMapper.writeValueAsString(rawMetadata));
                        } catch (JsonProcessingException e) {
                            log.warn("Failed to serialize metadata for turn_id={}", turnId, e);
                        }
                    }

                    TurnEntity entity = TurnEntity.create(
                            turnId,
                            sessionId,
                            correlationId,
                            inputType,
                            inputContent,
                            metadataJson,
                            timestamp);
                    entity.setTenantId(session.getTenantId());
                    entity.setTurnNumber(turnNumber);
                    entity.setRole("user");
                    if (responseAudioPath != null) {
                        entity.setResponseAudioPath(responseAudioPath);
                    }

                    return turnRepository.save(entity)
                            .map(saved -> new TurnResponse(
                                    saved.getTurnId(),
                                    saved.getSessionId(),
                                    saved.getTenantId(),
                                    ProcessingState.QUEUED,
                                    "Turn queued for processing"));
                });
    }

    private Mono<Void> ensureLegacySessionExists(com.vnova.core.session.entity.ConversationSessionEntity conversationSession) {
        return ensureLegacyUserExists(conversationSession)
                .then(legacySessionRepository.findById(conversationSession.getSessionId()))
                .switchIfEmpty(Mono.defer(() -> {
                    SessionEntity legacySession = new SessionEntity();
                    Instant createdAt = conversationSession.getCreatedAt() != null
                            ? conversationSession.getCreatedAt()
                            : Instant.now();
                    legacySession.setId(conversationSession.getSessionId());
                    legacySession.setTenantId(conversationSession.getTenantId());
                    legacySession.setUserId(parseUserId(conversationSession.getUserId()));
                    legacySession.setSessionIdValue(conversationSession.getSessionId().toString());
                    legacySession.setStartedAt(createdAt);
                    legacySession.setLastActiveAt(createdAt);
                    legacySession.setCreatedAt(createdAt);
                    legacySession.setUpdatedAt(conversationSession.getUpdatedAt() != null
                            ? conversationSession.getUpdatedAt()
                            : createdAt);
                    legacySession.markNew();
                    return legacySessionRepository.save(legacySession);
                }))
                .then();
    }

    private Mono<Void> ensureLegacyUserExists(com.vnova.core.session.entity.ConversationSessionEntity conversationSession) {
        UUID userId = parseUserId(conversationSession.getUserId());
        return legacyUserRepository.findById(userId)
                .switchIfEmpty(Mono.defer(() -> {
                    Instant createdAt = conversationSession.getCreatedAt() != null
                            ? conversationSession.getCreatedAt()
                            : Instant.now();
                    LegacyUserEntity legacyUser = new LegacyUserEntity();
                    legacyUser.setId(userId);
                    legacyUser.setTenantId(conversationSession.getTenantId());
                    legacyUser.setExternalId(userId.toString());
                    legacyUser.setDisplayName("conversation-session-user");
                    legacyUser.setCreatedAt(createdAt);
                    legacyUser.setUpdatedAt(conversationSession.getUpdatedAt() != null
                            ? conversationSession.getUpdatedAt()
                            : createdAt);
                    legacyUser.markNew();
                    return legacyUserRepository.save(legacyUser);
                }))
                .then();
    }

    private UUID parseUserId(String userId) {
        try {
            return UUID.fromString(userId);
        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException("Conversation session has invalid user_id: " + userId, ex);
        }
    }

    public Flux<ServerSentEvent<TurnStreamEvent>> streamTurnUpdates(UUID turnId) {
        return turnRepository.findById(turnId)
                .switchIfEmpty(Mono.error(new TurnNotFoundException("Turn does not exist")))
                .flatMapMany(turn -> {
                    TurnStreamEvent event1 = new TurnStreamEvent(turnId, turn.getSessionId(), ProcessingState.RECEIVED, "Turn received", Instant.now());

                    return Flux.concat(
                            Flux.just(ServerSentEvent.<TurnStreamEvent>builder().event("turn_update").data(event1).build()),
                            Flux.just(event1)
                                    .delayElements(Duration.ofSeconds(1))
                                    .map(e -> ServerSentEvent.<TurnStreamEvent>builder().event("turn_update").data(
                                            new TurnStreamEvent(turnId, turn.getSessionId(), ProcessingState.PROCESSING, "Turn is processing", Instant.now()))
                                            .build()),
                            Flux.just(event1)
                                    .delayElements(Duration.ofSeconds(1))
                                    .map(e -> ServerSentEvent.<TurnStreamEvent>builder().event("turn_update").data(
                                            new TurnStreamEvent(turnId, turn.getSessionId(), ProcessingState.COMPLETED, "Turn completed", Instant.now()))
                                            .build()));
                });
    }
}
