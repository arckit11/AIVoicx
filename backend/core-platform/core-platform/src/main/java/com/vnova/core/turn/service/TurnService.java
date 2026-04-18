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
import com.vnova.core.session.repository.ConversationSessionRepository;
import com.vnova.core.turn.dto.CreateTurnRequest;
import com.vnova.core.turn.dto.ProcessingState;
import com.vnova.core.turn.dto.TurnResponse;
import com.vnova.core.turn.dto.TurnStreamEvent;
import com.vnova.core.turn.entity.TurnEntity;
import com.vnova.core.turn.exception.SessionNotFoundException;
import com.vnova.core.turn.exception.TurnNotFoundException;
import com.vnova.core.turn.repository.TurnRepository;

import io.r2dbc.postgresql.codec.Json;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Control-plane service for ingesting and queueing conversational turns.
 *
 * <p>This service must remain latency-critical and must not call AI/LLM providers
 * synchronously. Its responsibilities are limited to turn validation, persistence,
 * event emission, and queueing for background processing.</p>
 */
@Service
public class TurnService {

    private static final Logger log = LoggerFactory.getLogger(TurnService.class);

    private final TurnRepository turnRepository;
    private final ConversationSessionRepository sessionRepository;
    private final ObjectMapper objectMapper;
<<<<<<< HEAD
    private final LLMService llmService;
<<<<<<< HEAD
    private final com.vnova.core.turn.pipeline.providers.ElevenLabsTtsProvider ttsProvider;

    public TurnService(TurnRepository turnRepository, ConversationSessionRepository sessionRepository, ObjectMapper objectMapper, LLMService llmService, com.vnova.core.turn.pipeline.providers.ElevenLabsTtsProvider ttsProvider) {
=======
    private final ContextAwarenessService contextAwarenessService;
    private final LatencyTracker latencyTracker;
    private final TurnSequencer turnSequencer;
    private final VoiceMetricsCollector metricsCollector;
=======
    private final EventPublisher eventPublisher;
    private final QueueService queueService;
>>>>>>> acf23970f9e98c197cb1c821674e7b09b2c43b4c

    public TurnService(
            TurnRepository turnRepository,
            ConversationSessionRepository sessionRepository,
            ObjectMapper objectMapper,
<<<<<<< HEAD
            LLMService llmService,
            ContextAwarenessService contextAwarenessService,
            LatencyTracker latencyTracker,
            TurnSequencer turnSequencer,
            VoiceMetricsCollector metricsCollector) {
>>>>>>> 536ad31bf62081e42ee0a5bfe7b8547434a5158d
        this.turnRepository = turnRepository;
        this.sessionRepository = sessionRepository;
        this.objectMapper = objectMapper;
        this.llmService = llmService;
<<<<<<< HEAD
        this.ttsProvider = ttsProvider;
    }

    public Mono<TurnResponse> processTurn(CreateTurnRequest request, UUID correlationId) {
        return processTurn(request, correlationId, null);
    }

    /**
     * Accepts a turn request with an optional pre-assigned turnId.
     */
    public Mono<TurnResponse> processTurn(CreateTurnRequest request, UUID correlationId, UUID turnId) {
        final UUID activeTurnId = turnId != null ? turnId : UUID.randomUUID();
=======
        this.contextAwarenessService = contextAwarenessService;
        this.latencyTracker = latencyTracker;
        this.turnSequencer = turnSequencer;
        this.metricsCollector = metricsCollector;
=======
            EventPublisher eventPublisher,
            QueueService queueService) {
        this.turnRepository = turnRepository;
        this.sessionRepository = sessionRepository;
        this.objectMapper = objectMapper;
        this.eventPublisher = eventPublisher;
        this.queueService = queueService;
>>>>>>> acf23970f9e98c197cb1c821674e7b09b2c43b4c
    }

    /**
     * Accepts and queues a turn request for asynchronous downstream processing.
     *
     * @param request the validated request payload
     * @param correlationId unique correlation ID for tracing
     * @return Mono emitting the queued turn response
     */
    public Mono<TurnResponse> processTurn(CreateTurnRequest request, UUID correlationId) {
<<<<<<< HEAD
        // Record turn start for latency measurement
        latencyTracker.recordTurnStart(correlationId);
>>>>>>> 536ad31bf62081e42ee0a5bfe7b8547434a5158d
=======
        // Step 1: Validate early, before any async operations
        try {
            log.debug("Step 1: Validating turn request | correlation_id={}", correlationId);
            validateRequest(request);
            log.debug("Step 1: Validation complete | correlation_id={}", correlationId);
        } catch (IllegalArgumentException | BadRequestException e) {
            log.error("Step 1 failed: Request validation | error={}", e.getMessage());
            return Mono.error(e);
        }
>>>>>>> acf23970f9e98c197cb1c821674e7b09b2c43b4c
        
        // Step 2: Parse session_id safely
        UUID sessionId;
        try {
            log.debug("Step 2: Parsing session_id | session_id={} | correlation_id={}", request.sessionId(), correlationId);
            sessionId = UUID.fromString(request.sessionId());
            log.debug("Step 2: Session ID parsed successfully | correlation_id={}", correlationId);
        } catch (IllegalArgumentException e) {
            log.error("Step 2 failed: Invalid session_id format | session_id={}", request.sessionId());
            return Mono.error(new BadRequestException("INVALID_SESSION_ID", 
                String.format("session_id '%s' is not a valid UUID", request.sessionId())));
        }

        UUID turnId = UUID.randomUUID();
        
        log.info("Turn processing initiated | turn_id={} | session_id={} | correlation_id={}", 
                turnId, sessionId, correlationId);

        // Step 3: Create turn in database
        return createTurnInternal(
                sessionId,
                correlationId,
                turnId,
                request.inputType(),
                request.inputContent(),
                request.metadata())
                .doOnNext(createdTurn -> log.debug("Step 3: Turn created in database | turn_id={} | session_id={}", 
                        createdTurn.turnId(), createdTurn.sessionId()))
                .flatMap(createdTurn -> {
                    // Step 4: Publish event (non-blocking, no error propagation to client)
                    try {
                        log.debug("Step 4: Publishing TurnRequestedEvent | turn_id={}", createdTurn.turnId());
                        eventPublisher.publish(new TurnRequestedEvent(
                                createdTurn.turnId().toString(),
                                createdTurn.sessionId().toString(),
                                correlationId != null ? correlationId.toString() : null));
                        log.debug("Step 4: Event published successfully | turn_id={}", createdTurn.turnId());
                    } catch (Exception e) {
                        log.warn("Step 4 warning: Event publishing failed (not failing request) | turn_id={} | error={}", 
                                createdTurn.turnId(), e.getMessage());
                        // Intentionally swallow - event publishing should never fail the request
                    }

                    // Step 5: Enqueue turn (non-blocking)
                    try {
                        log.debug("Step 5: Enqueueing turn | turn_id={}", createdTurn.turnId());
                        queueService.enqueueTurn(createdTurn.turnId());
                        log.info("Step 5: Turn enqueued successfully | turn_id={} | session_id={} | tenant_id={} | correlation_id={}",
                                createdTurn.turnId(), createdTurn.sessionId(), createdTurn.tenantId(), correlationId);
                    } catch (Exception e) {
                        log.error("Step 5 failed: Queueing failed | turn_id={} | error={}", createdTurn.turnId(), e.getMessage());
                        // For now, propagate the error - queueing is critical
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
        
        // Validate session_id is a valid UUID format
        if (request.sessionId().isBlank()) {
            throw new BadRequestException("INVALID_SESSION_ID", "session_id cannot be blank");
        }
        
<<<<<<< HEAD
        // Current user input
        promptBuilder.append("CURRENT REQUEST:\n");
        promptBuilder.append(currentInput);
        
        return promptBuilder.toString();
    }

    /**
     * Get system message for LLM.
     */
    private String getSystemMessage() {
        return """
            You are an AI assistant for "Voix Nova", a premium e-commerce site.
            Use conversation history to provide context-aware responses.
            Avoid repeating information already mentioned.
            Categorize the user's intent and return ONLY a JSON object with this schema:
            {
              "intent": "NAVIGATE" | "ADD_TO_CART" | "REMOVE_FROM_CART" | "PROCEED" | "UNKNOWN",
              "target": "page_name" | "product_name" | "item_reference",
              "feedback": "A short, friendly confirmation message",
              "context_used": true|false
            }
            Available Pages: home, electronics, apparel, accessories, cart, checkout, tracking
            """;
<<<<<<< HEAD
        
        LLMRequest llmRequest = LLMRequest.of(request.inputContent(), systemMessage);
        llmRequest.setSessionId(request.sessionId().toString());
        
        return createTurnInternal(request.sessionId(), correlationId, activeTurnId, request.inputType(), request.inputContent(), request.metadata())
            .flatMap(initialResponse -> 
                Mono.fromFuture(llmService.generateAsync(llmRequest))
                    .flatMap(llmResponse -> {
                        String rawText = llmResponse.getContent();
                        String cleanJson = rawText.replace("```json", "").replace("```", "").trim();
                        
                        String feedback = "Done.";
                        try {
                            com.fasterxml.jackson.databind.JsonNode root = objectMapper.readTree(cleanJson);
                            if (root.has("feedback")) {
                                feedback = root.get("feedback").asText();
                            }
                        } catch (Exception e) {
                            log.warn("Could not parse LLM JSON for feedback extraction: {}", e.getMessage());
                        }
                        
                        final String finalJson = cleanJson;
                        // Use the TTS provider to synthesize, then update DB
                        return ttsProvider.synthesize(feedback)
                                .flatMap(audioPath -> turnRepository.findById(activeTurnId)
                                        .flatMap(entity -> {
                                            entity.setResponseAudioPath(audioPath);
                                            return turnRepository.save(entity);
                                        })
                                        .thenReturn(audioPath))
                                .thenReturn(new TurnResponse(
                                    initialResponse.turnId(),
                                    initialResponse.sessionId(),
                                    ProcessingState.COMPLETED,
                                    finalJson
                                ));
                    })
                    .onErrorResume(e -> {
                        log.error("LLM or TTS processing failed for turn={}", activeTurnId, e);
                        return Mono.just(new TurnResponse(
                            initialResponse.turnId(),
                            initialResponse.sessionId(),
                            ProcessingState.FAILED,
                            "Turn accepted but processing failed: " + e.getMessage()
                        ));
                    })
            )
            .doOnSuccess(res -> log.info("Turn processed | session={} | turn={} | correlation={} | state={}", 
                request.sessionId(), activeTurnId, correlationId, res.processingState()));
=======
>>>>>>> 536ad31bf62081e42ee0a5bfe7b8547434a5158d
=======
        try {
            UUID.fromString(request.sessionId());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("INVALID_SESSION_ID", 
                String.format("session_id '%s' is not a valid UUID", request.sessionId()));
        }
>>>>>>> acf23970f9e98c197cb1c821674e7b09b2c43b4c
    }

    /**
     * Shared internal logic for building and persisting Turn records across Text and Voice.
     */
    public Mono<TurnResponse> createTurnInternal(UUID sessionId, UUID correlationId, UUID turnId, com.vnova.core.turn.dto.InputType inputType, String inputContent, com.vnova.core.turn.dto.TurnMetadata rawMetadata) {
        return createTurnInternal(sessionId, correlationId, turnId, inputType, inputContent, rawMetadata, null);
    }

    /**
     * Shared internal logic for building and persisting Turn records across Text and Voice.
     * @param responseAudioPath optional path to synthesized audio file (for voice responses)
     */
    public Mono<TurnResponse> createTurnInternal(UUID sessionId, UUID correlationId, UUID turnId, com.vnova.core.turn.dto.InputType inputType, String inputContent, com.vnova.core.turn.dto.TurnMetadata rawMetadata, String responseAudioPath) {
        OffsetDateTime timestamp = OffsetDateTime.now();

        log.debug("TurnService.createTurnInternal started | turn_id={} | session_id={} | correlation_id={}", 
                turnId, sessionId, correlationId);

        return sessionRepository.findById(sessionId)
                .doOnNext(session -> log.debug("Session found | session_id={} | tenant_id={}", 
                        sessionId, session.getTenantId()))
                .doOnError(error -> log.error("Session query error [session_id={}] | error_type={} | error_msg={}", 
                        sessionId, error.getClass().getSimpleName(), error.getMessage(), error))
                .switchIfEmpty(Mono.error(new SessionNotFoundException("Session does not exist")))
                .flatMap(session -> {
                    if (session.getTenantId() == null) {
                        return Mono.error(new IllegalStateException("Session missing tenant_id"));
                    }
                    
                    Json metadataJson = null;
                    if (rawMetadata != null) {
                        try {
                            String jsonString = objectMapper.writeValueAsString(rawMetadata);
                            metadataJson = Json.of(jsonString);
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
                            timestamp
                        );
                    entity.setTenantId(session.getTenantId());
                    entity.setRole("user");
                    
                    // Set the synthesized audio path if provided (from TTS)
                    if (responseAudioPath != null) {
                        entity.setResponseAudioPath(responseAudioPath);
                    }

                    log.debug("About to save turn entity | turn_id={} | session_id={} | tenant_id={}", 
                            turnId, sessionId, session.getTenantId());

                    return turnRepository.save(entity)
                            .doOnNext(saved -> log.debug("Turn saved successfully | turn_id={} | session_id={}", 
                                    saved.getTurnId(), saved.getSessionId()))
                            .doOnError(error -> log.error("Turn save failed [turn_id={}] | error_type={} | error_msg={}", 
                                    turnId, error.getClass().getSimpleName(), error.getMessage(), error))
                            .map(saved -> {
                                try {
                                    log.debug("Building TurnResponse | turn_id={}", saved.getTurnId());
                                    return new TurnResponse(
                                            saved.getTurnId(),
                                            saved.getSessionId(),
                                            saved.getTenantId(),
                                            ProcessingState.QUEUED,
                                            "Turn accepted successfully"
                                    );
                                } catch (Exception e) {
                                    log.error("Failed to build TurnResponse | turn_id={} | error={}", 
                                            saved.getTurnId(), e.getMessage());
                                    // Return fallback response with essential data
                                    return new TurnResponse(
                                            saved.getTurnId(),
                                            saved.getSessionId(),
                                            saved.getTenantId(),
                                            ProcessingState.QUEUED,
                                            "Turn queued for processing"
                                    );
                                }
                            });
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
