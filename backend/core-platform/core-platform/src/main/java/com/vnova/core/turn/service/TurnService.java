package com.vnova.core.turn.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vnova.core.turn.dto.CreateTurnRequest;
import com.vnova.core.turn.dto.TurnResponse;
import com.vnova.core.turn.dto.ProcessingState;
import com.vnova.core.turn.entity.TurnEntity;
import com.vnova.core.turn.repository.TurnRepository;
import com.vnova.core.session.repository.ConversationSessionRepository;
import com.vnova.core.turn.dto.TurnStreamEvent;
import com.vnova.core.turn.exception.SessionNotFoundException;
import com.vnova.core.turn.exception.TurnNotFoundException;
import io.r2dbc.postgresql.codec.Json;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.http.codec.ServerSentEvent;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Service orchestrating the processing of conversational turns.
 */
@Service
public class TurnService {

    private static final Logger log = LoggerFactory.getLogger(TurnService.class);

    private final TurnRepository turnRepository;
    private final ConversationSessionRepository sessionRepository;
    private final ObjectMapper objectMapper;

    public TurnService(TurnRepository turnRepository, ConversationSessionRepository sessionRepository, ObjectMapper objectMapper) {
        this.turnRepository = turnRepository;
        this.sessionRepository = sessionRepository;
        this.objectMapper = objectMapper;
    }

    /**
     * Accepts a turn request, persists it to the database, and returns a response.
     *
     * @param request the validated request payload
     * @return Mono of the response indicating RECEIVED status
     */
    public Mono<TurnResponse> processTurn(CreateTurnRequest request, UUID correlationId) {
        UUID turnId = UUID.randomUUID();
        return createTurnInternal(request.sessionId(), correlationId, turnId, request.inputType(), request.inputContent(), request.metadata())
            .doOnSuccess(res -> log.info("Turn accepted | session={} | turn={} | correlation={}", request.sessionId(), turnId, correlationId));
    }

    /**
     * Shared internal logic for building and persisting Turn records across Text and Voice.
     */
    public Mono<TurnResponse> createTurnInternal(UUID sessionId, UUID correlationId, UUID turnId, com.vnova.core.turn.dto.InputType inputType, String inputContent, com.vnova.core.turn.dto.TurnMetadata rawMetadata) {
        OffsetDateTime timestamp = OffsetDateTime.now();

        return sessionRepository.findById(sessionId)
                .switchIfEmpty(Mono.error(new SessionNotFoundException("Session does not exist")))
                .flatMap(session -> {
                    // Turn log happens in processTurn caller instead, so this is just internal validation logging
                    
                    Json metadataJson = null;
                    if (rawMetadata != null) {
                        try {
                            String jsonString = objectMapper.writeValueAsString(rawMetadata);
                            metadataJson = Json.of(jsonString);
                        } catch (JsonProcessingException e) {
                            log.warn("Failed to serialize metadata for turn_id={}", turnId, e);
                        }
                    }

                    TurnEntity entity = new TurnEntity(
                            turnId,
                            sessionId,
                            correlationId,
                            inputType,
                            inputContent,
                            metadataJson,
                            timestamp
                    );

                    return turnRepository.save(entity)
                            .map(saved -> new TurnResponse(
                                    saved.getTurnId(),
                                    saved.getSessionId(),
                                    ProcessingState.QUEUED,
                                    "Turn accepted successfully"
                            ));
                });
    }

    /**
     * Subscribes to updates for a specific conversational turn.
     * Mocks a Server-Sent Events flow.
     */
    public Flux<ServerSentEvent<TurnStreamEvent>> streamTurnUpdates(UUID turnId) {
        return turnRepository.findById(turnId)
                .switchIfEmpty(Mono.error(new TurnNotFoundException("Turn does not exist")))
                .flatMapMany(turn -> {
                    log.info("Streaming started | turnId={} | sessionId={}", turnId, turn.getSessionId());

                    TurnStreamEvent event1 = new TurnStreamEvent(turnId, turn.getSessionId(), ProcessingState.RECEIVED, "Turn received", Instant.now());
                    
                    return Flux.concat(
                            Flux.just(ServerSentEvent.<TurnStreamEvent>builder().event("turn_update").data(event1).build()),
                            
                            Flux.just(event1) // Dummy item to map from after delay
                                .delayElements(Duration.ofSeconds(1))
                                .map(e -> ServerSentEvent.<TurnStreamEvent>builder().event("turn_update").data(
                                    new TurnStreamEvent(turnId, turn.getSessionId(), ProcessingState.PROCESSING, "Turn is processing", Instant.now())
                                ).build()),
                                
                            Flux.just(event1)
                                .delayElements(Duration.ofSeconds(1))
                                .map(e -> ServerSentEvent.<TurnStreamEvent>builder().event("turn_update").data(
                                    new TurnStreamEvent(turnId, turn.getSessionId(), ProcessingState.COMPLETED, "Turn completed", Instant.now())
                                ).build())
                    );
                });
    }
}
