package com.vnova.core.turn.service;

import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vnova.contracts.llm.LLMException;
import com.vnova.contracts.llm.LLMRequest;
import com.vnova.contracts.llm.LLMService;
import com.vnova.core.memory.entity.LegacyUserEntity;
import com.vnova.core.memory.entity.SessionEntity;
import com.vnova.core.memory.repository.LegacyUserRepository;
import com.vnova.core.memory.repository.SessionRepository;
import com.vnova.core.session.repository.ConversationSessionRepository;
import com.vnova.core.turn.dto.CreateTurnRequest;
import com.vnova.core.turn.dto.ProcessingState;
import com.vnova.core.turn.dto.TurnResponse;
import com.vnova.core.turn.dto.TurnStreamEvent;
import com.vnova.core.turn.entity.TurnEntity;
import com.vnova.core.turn.exception.SessionNotFoundException;
import com.vnova.core.turn.exception.TurnNotFoundException;
import com.vnova.core.turn.repository.TurnRepository;
import com.vnova.core.turn.service.context.ContextAwarenessService;
import com.vnova.core.turn.service.context.ConversationContext;

import io.r2dbc.postgresql.codec.Json;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Service orchestrating the processing of conversational turns.
 * Features:
 * - Context-aware processing with conversation history
 * - Multi-turn conversation memory
 * - Latency measurement and SLA tracking
 * - Metrics collection for observability
 */
@Service
public class TurnService {

    private static final Logger log = LoggerFactory.getLogger(TurnService.class);

    private final TurnRepository turnRepository;
    private final ConversationSessionRepository sessionRepository;
    private final SessionRepository legacySessionRepository;
    private final LegacyUserRepository legacyUserRepository;
    private final ObjectMapper objectMapper;
    private final LLMService llmService;
    private final ContextAwarenessService contextAwarenessService;
    private final LatencyTracker latencyTracker;
    private final TurnSequencer turnSequencer;
    private final VoiceMetricsCollector metricsCollector;

    public TurnService(
            TurnRepository turnRepository,
            ConversationSessionRepository sessionRepository,
            SessionRepository legacySessionRepository,
            LegacyUserRepository legacyUserRepository,
            ObjectMapper objectMapper,
            LLMService llmService,
            ContextAwarenessService contextAwarenessService,
            LatencyTracker latencyTracker,
            TurnSequencer turnSequencer,
            VoiceMetricsCollector metricsCollector) {
        this.turnRepository = turnRepository;
        this.sessionRepository = sessionRepository;
        this.legacySessionRepository = legacySessionRepository;
        this.legacyUserRepository = legacyUserRepository;
        this.objectMapper = objectMapper;
        this.llmService = llmService;
        this.contextAwarenessService = contextAwarenessService;
        this.latencyTracker = latencyTracker;
        this.turnSequencer = turnSequencer;
        this.metricsCollector = metricsCollector;
    }

    /**
     * Accepts a turn request with full context awareness.
     * Retrieves conversation history, builds context-aware prompt, and processes with LLM.
     *
     * @param request the validated request payload
     * @param correlationId unique correlation ID for tracing
     * @return Mono of the response with context-aware processing
     */
    public Mono<TurnResponse> processTurn(CreateTurnRequest request, UUID correlationId) {
        // Record turn start for latency measurement
        latencyTracker.recordTurnStart(correlationId);
        
        UUID turnId = UUID.randomUUID();
        UUID sessionId = request.sessionId();
        
        // Sequence processing per session to avoid out-of-order execution
        return turnSequencer.sequencedProcess(sessionId, processTurnInternal(request, correlationId, turnId))
                .doOnSuccess(res -> {
                    latencyTracker.recordTurnComplete(correlationId);
                    metricsCollector.recordTurnCompleted();
                })
                .doOnError(error -> {
                    latencyTracker.recordTurnComplete(correlationId);
                    metricsCollector.recordTurnFailed(error.getClass().getSimpleName());
                });
    }

    /**
     * Internal turn processing with context awareness.
     */
    private Mono<TurnResponse> processTurnInternal(CreateTurnRequest request, UUID correlationId, UUID turnId) {
        UUID sessionId = request.sessionId();
        
        // Step 1: Retrieve conversation history and analyze context
        return turnRepository.countBySessionId(sessionId)
                .defaultIfEmpty(0L)
                .flatMap(existingTurnCount -> retrieveConversationHistory(sessionId)
                .flatMap(history -> {
                    int turnNumber = Math.toIntExact(existingTurnCount) + 1;

                    // Step 2: Analyze context for this conversation
                    return contextAwarenessService.analyzeContext(sessionId, null, turnNumber)
                            .map(context -> new Object[] { history, context, turnNumber })
                            .onErrorReturn(new Object[] { history, null, turnNumber });
                })
                .flatMap(ctxArray -> {
                    @SuppressWarnings("unchecked")
                    List<TurnEntity> history = (List<TurnEntity>) ctxArray[0];
                    ConversationContext context = (ConversationContext) ctxArray[1];
                    int turnNumber = (int) ctxArray[2];
                    
                    // Step 3: Build context-aware prompt
                    String contextPrompt = buildContextAwarePrompt(
                            request.inputContent(),
                            history,
                            context,
                            request.sessionId()
                    );
                    
                    // Step 4: Persist turn and process with LLM
                    return createTurnInternal(sessionId, correlationId, turnId, turnNumber,
                            request.inputType(), request.inputContent(), request.metadata())
                            .flatMap(persistedTurn -> {
                                // Step 5: Call LLM with context-aware prompt
                                LLMRequest llmRequest = LLMRequest.of(contextPrompt, getSystemMessage());
                                llmRequest.setSessionId(sessionId.toString());
                                
                                return Mono.defer(() -> Mono.fromFuture(llmService.generateAsync(llmRequest)))
                                        .map(llmResponse -> {
                                            String rawText = llmResponse.getContent();
                                            String cleanJson = rawText.replace("```json", "").replace("```", "").trim();
                                            
                                            metricsCollector.recordTurnCompleted();
                                            
                                            return new TurnResponse(
                                                    persistedTurn.turnId(),
                                                    persistedTurn.sessionId(),
                                                    ProcessingState.COMPLETED,
                                                    cleanJson
                                            );
                                        })
                                        .onErrorResume(e -> {
                                            log.error("LLM processing failed for turn={}", turnId, e);
                                            metricsCollector.recordError("LLM_FAILURE");
                                            return Mono.just(new TurnResponse(
                                                    persistedTurn.turnId(),
                                                    persistedTurn.sessionId(),
                                                    ProcessingState.FAILED,
                                                    "Turn accepted but AI processing failed: " + e.getMessage()
                                            ));
                                        });
                            });
                }))
                .doOnSuccess(res -> log.info("Turn processed with context | session={} | turn={} | correlation={} | state={}", 
                        sessionId, turnId, correlationId, res.processingState()))
                .onErrorResume(error -> {
                    log.error("Turn processing failed | session={} | turn={} | correlation={}", sessionId, turnId, correlationId, error);
                    return Mono.just(new TurnResponse(
                            turnId,
                            sessionId,
                            ProcessingState.FAILED,
                            resolveFailureMessage(error)));
                });
    }

    private String resolveFailureMessage(Throwable error) {
        if (error instanceof SessionNotFoundException) {
            return error.getMessage();
        }
        if (error instanceof LLMException) {
            return "Turn accepted but AI processing failed: " + error.getMessage();
        }

        String message = error != null ? error.getMessage() : null;
        if (message != null && !message.isBlank()) {
            return "Turn processing failed: " + message;
        }
        return "Unexpected error processing turn";
    }

    /**
     * Retrieve conversation history for a session.
     */
    private Mono<List<TurnEntity>> retrieveConversationHistory(UUID sessionId) {
        // For now, return empty list. In production, would query database for turn history
        // This requires extending TurnRepository with: List<TurnEntity> findBySessionIdOrderByCreatedAtDesc(UUID sessionId)
        return Mono.just(List.of());
    }

    /**
     * Build context-aware prompt by incorporating conversation history.
     */
    private String buildContextAwarePrompt(
            String currentInput,
            List<TurnEntity> history,
            ConversationContext context,
            UUID sessionId) {
        
        StringBuilder promptBuilder = new StringBuilder();
        
        // Include previous turns if available
        if (!history.isEmpty()) {
            promptBuilder.append("CONVERSATION HISTORY:\n");
            history.stream()
                    .limit(5) // Last 5 turns for context
                    .forEach(turn -> {
                        promptBuilder.append("- User: ").append(turn.getInputContent()).append("\n");
                    });
            promptBuilder.append("\n");
        }
        
        // Include context analysis if available
        if (context != null) {
            promptBuilder.append("CONTEXT:\n");
            promptBuilder.append("- Turn Number: ").append(context.getTurnNumber()).append("\n");
            if (context.getLastUserIntent() != null) {
                promptBuilder.append("- User Intent: ").append(context.getLastUserIntent()).append("\n");
            }
            promptBuilder.append("\n");
        }
        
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

    public Mono<TurnResponse> createTurnInternal(UUID sessionId, UUID correlationId, UUID turnId, int turnNumber, com.vnova.core.turn.dto.InputType inputType, String inputContent, com.vnova.core.turn.dto.TurnMetadata rawMetadata) {
        return createTurnInternal(sessionId, correlationId, turnId, turnNumber, inputType, inputContent, rawMetadata, null);
    }

    /**
     * Shared internal logic for building and persisting Turn records across Text and Voice.
     * @param responseAudioPath optional path to synthesized audio file (for voice responses)
     */
    public Mono<TurnResponse> createTurnInternal(UUID sessionId, UUID correlationId, UUID turnId, int turnNumber, com.vnova.core.turn.dto.InputType inputType, String inputContent, com.vnova.core.turn.dto.TurnMetadata rawMetadata, String responseAudioPath) {
        OffsetDateTime timestamp = OffsetDateTime.now();

        return sessionRepository.findById(sessionId)
                .switchIfEmpty(Mono.error(new SessionNotFoundException("Session does not exist")))
                .flatMap(session -> ensureLegacySessionExists(session)
                .thenReturn(session))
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
                            metricsCollector.recordError("METADATA_SERIALIZATION_FAILED");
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
                    entity.setTurnNumber(turnNumber);
                    entity.setRole("user");
                    
                    // Set the synthesized audio path if provided (from TTS)
                    if (responseAudioPath != null) {
                        entity.setResponseAudioPath(responseAudioPath);
                    }

                    return turnRepository.save(entity)
                            .map(saved -> new TurnResponse(
                                    saved.getTurnId(),
                                    saved.getSessionId(),
                                    ProcessingState.QUEUED,
                                    "Turn accepted successfully"
                            ));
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
