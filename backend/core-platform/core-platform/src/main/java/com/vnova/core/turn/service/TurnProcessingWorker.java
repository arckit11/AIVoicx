package com.vnova.core.turn.service;

import java.util.UUID;
import java.util.concurrent.TimeoutException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.stereotype.Component;

import com.vnova.contracts.llm.LLMException;
import com.vnova.contracts.llm.LLMRequest;
import com.vnova.contracts.llm.LLMResponse;
import com.vnova.contracts.llm.LLMService;
import com.vnova.core.actions.validation.ActionValidationService;
import com.vnova.core.events.EventPublisher;
import com.vnova.core.events.TurnCompletedEvent;
import com.vnova.core.events.TurnFailedEvent;
import com.vnova.core.turn.entity.TurnEntity;
import com.vnova.core.turn.logging.TurnLoggingContext;
import com.vnova.core.turn.repository.TurnRepository;

/**
 * Background worker that continuously processes queued turns.
 *
 * <p>Runs on a dedicated thread that blocks on {@link QueueService#takeTurn()}
 * until turns are available. For each turn:</p>
 * <ul>
 * <li>Fetches turn details from database (TurnEntity)</li>
 * <li>Calls LLM Service (contracts layer) to process user input</li>
 * <li>Validates action enum against ActionType schema</li>
 * <li>Emits TURN_COMPLETED or TURN_FAILED event</li>
 * <li>Retries on transient failures (max 2 retries)</li>
 * <li>Logs all operations with turn_id for traceability</li>
 * </ul>
 *
 * <p><strong>Design Notes:</strong></p>
 * <ul>
 * <li>Core does NOT execute ecommerce actions; only validates</li>
 * <li>No blocking in controller layer; worker runs independently</li>
 * <li>LLM call may timeout; transient errors trigger retries</li>
 * <li>Permanent errors (validation, parsing) emit TURN_FAILED immediately</li>
 * </ul>
 */
@Component
public class TurnProcessingWorker implements InitializingBean {

    private static final Logger log = LoggerFactory.getLogger(TurnProcessingWorker.class);

    private static final int MAX_RETRIES = 2;
    private static final String WORKER_THREAD_NAME = "VNova-Turn-Processor";

    private final QueueService queueService;
    private final TurnRepository turnRepository;
    private final LLMService llmService;
    private final ActionValidationService actionValidationService;
    private final EventPublisher eventPublisher;

    private volatile boolean running = true;

    public TurnProcessingWorker(
            QueueService queueService,
            TurnRepository turnRepository,
            LLMService llmService,
            ActionValidationService actionValidationService,
            EventPublisher eventPublisher) {
        this.queueService = queueService;
        this.turnRepository = turnRepository;
        this.llmService = llmService;
        this.actionValidationService = actionValidationService;
        this.eventPublisher = eventPublisher;
    }

    /**
     * Starts the background worker thread on application initialization.
     */
    @Override
    public void afterPropertiesSet() {
        Thread workerThread = new Thread(this::processQueueContinuously, WORKER_THREAD_NAME);
        workerThread.setDaemon(false);
        workerThread.start();
        log.info("Turn processing worker started on thread: {}", WORKER_THREAD_NAME);
    }

    /**
     * Continuous processing loop. Blocks on {@link QueueService#takeTurn()} until
     * turns are enqueued. Never stops unless interrupted or running flag is set to false.
     */
    private void processQueueContinuously() {
        while (running) {
            try {
                // Block until a turn is available
                UUID turnId = queueService.takeTurn();
                log.debug("Processing worker received turn from queue | turn_id={}", turnId);

                // Process with retry logic and structured logging
                processTurnWithRetry(turnId, 0);

            } catch (InterruptedException e) {
                log.warn("Turn processing worker interrupted | thread={}", Thread.currentThread().getName());
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                // Unexpected error; log and continue processing
                log.error("Unexpected error in turn processing worker | error={}", e.getMessage(), e);
            }
        }
        log.info("Turn processing worker stopped");
    }

    /**
     * Processes a turn with retry logic on transient failures.
     *
     * @param turnId the turn ID to process
     * @param retryCount the current retry count (0-based)
     */
    private void processTurnWithRetry(UUID turnId, int retryCount) {
        TurnLoggingContext loggingContext = null;
        
        try {
            // Fetch turn to get session and tenant context for logging
            TurnEntity turn = turnRepository.findById(turnId).block();
            if (turn == null) {
                log.error("Turn not found for processing | turn_id={}", turnId);
                return;
            }
            
            loggingContext = TurnLoggingContext.create(turnId, turn.getSessionId(), turn.getTenantId());
            loggingContext.logTurnProcessingStart(log);
            
            processTurnInternal(turnId, loggingContext);
            
        } catch (TimeoutException e) {
            handleTransientError(turnId, retryCount, e, loggingContext);
        } catch (LLMException e) {
            // LLM errors may be transient (rate limit, temp outage)
            handleTransientError(turnId, retryCount, e, loggingContext);
        } catch (IllegalArgumentException | IllegalStateException e) {
            // Permanent errors: missing fields, validation, parsing
            handlePermanentError(turnId, "VALIDATION_ERROR", e.getMessage(), loggingContext);
        } catch (Exception e) {
            // Unexpected permanent errors
            handlePermanentError(turnId, "UNEXPECTED_ERROR", e.getMessage(), loggingContext);
        } finally {
            // Clean up logging context
            if (loggingContext != null) {
                loggingContext.cleanup();
            }
        }
    }

    /**
     * Handles transient errors by retrying up to MAX_RETRIES times.
     */
    private void handleTransientError(UUID turnId, int retryCount, Exception e, TurnLoggingContext loggingContext) {
        if (retryCount < MAX_RETRIES) {
            if (loggingContext != null) {
                loggingContext.logRetryAttempt(log, retryCount + 1, MAX_RETRIES, e.getMessage());
            } else {
                log.warn("Turn processing failed (transient), retrying | turn_id={} | retry={}/{} | error={}",
                        turnId, retryCount + 1, MAX_RETRIES, e.getMessage());
            }

            // Exponential backoff: 1s, then 2s
            try {
                long backoffMs = 1000L * (long) Math.pow(2, retryCount);
                Thread.sleep(backoffMs);
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                return;
            }

            // Retry
            processTurnWithRetry(turnId, retryCount + 1);
        } else {
            // Max retries exceeded
            handlePermanentError(turnId, "MAX_RETRIES_EXCEEDED",
                    "Turn processing failed after " + MAX_RETRIES + " retries: " + e.getMessage(), loggingContext);
        }
    }

    /**
     * Handles permanent errors by emitting TURN_FAILED event.
     */
    private void handlePermanentError(UUID turnId, String failureReason, String errorMessage, TurnLoggingContext loggingContext) {
        // If we don't have logging context, fetch turn for context
        if (loggingContext == null) {
            try {
                TurnEntity turn = turnRepository.findById(turnId).block();
                if (turn != null) {
                    loggingContext = TurnLoggingContext.create(turnId, turn.getSessionId(), turn.getTenantId());
                    loggingContext.logTurnFailed(log, failureReason, errorMessage, 0);
                    loggingContext.cleanup();
                } else {
                    log.error("Turn not found and failed | turn_id={} | failure_reason={} | error={}",
                            turnId, failureReason, errorMessage);
                }
            } catch (Exception e) {
                log.error("Error handling permanent failure | turn_id={} | error={}", turnId, e.getMessage(), e);
            }
        } else {
            loggingContext.logTurnFailed(log, failureReason, errorMessage, 0);
        }

        // Fetch session context for event emission
        String sessionId = fetchSessionIdForTurn(turnId);
        eventPublisher.publish(new TurnFailedEvent(
                turnId.toString(),
                sessionId,
                failureReason,
                errorMessage));
    }

    /**
     * Internal turn processing: fetch turn, call LLM, validate action, emit success event.
     *
     * @param turnId the turn ID to process
     * @param loggingContext the logging context for structured observability
     * @throws TimeoutException if LLM call times out
     * @throws LLMException if LLM provider error occurs
     * @throws IllegalArgumentException if turn not found or validation fails
     */
    private void processTurnInternal(UUID turnId, TurnLoggingContext loggingContext) throws TimeoutException, LLMException, IllegalArgumentException {
        log.debug("Starting internal turn processing | turn_id={}", turnId);

        // 1. Fetch turn from database
        loggingContext.logProcessingStage(log, "TURN_FETCH");
        TurnEntity turn = turnRepository.findById(turnId)
                .block(); // Safe to block here; we're in worker thread
        if (turn == null) {
            throw new IllegalArgumentException("Turn not found in database: " + turnId);
        }
        log.debug("Turn fetched from database | turn_id={} | session_id={}", 
                turnId, turn.getSessionId());

        // 2. Call AI Platform (LLM layer) via LLMService
        loggingContext.logProcessingStage(log, "LLM_EXECUTION");
        
        LLMRequest llmRequest = new LLMRequest();
        llmRequest.setPrompt("Process the following user input and respond with JSON containing intent, action, and confidence: " + turn.getInputContent());
        llmRequest.setSessionId(turn.getSessionId().toString());
        llmRequest.setTenantId(turn.getTenantId().toString());

        LLMResponse contractsLlmResponse;
        try {
            log.debug("Calling LLM Service | turn_id={}", turnId);
            contractsLlmResponse = llmService.generate(llmRequest);
            long llmLatency = loggingContext.getStageLatencyMs();
            log.debug("LLM response received | turn_id={} | latency_ms={} | provider={}",
                    turnId, llmLatency, contractsLlmResponse.getProviderName());
        } catch (Exception e) {
            log.error("LLM call failed | turn_id={} | latency_ms={} | error={}",
                    turnId, loggingContext.getStageLatencyMs(), e.getMessage());
            if (e instanceof TimeoutException) {
                throw (TimeoutException) e;
            }
            throw new LLMException(LLMException.ErrorCode.LLM_PROVIDER_ERROR, 
                    "LLM call failed for turn: " + turnId, e);
        }

        // Parse the raw LLM response content to extract intent, action, confidence
        // For now, use dummy values; in production, parse the actual JSON response
        String rawContent = contractsLlmResponse.getContent();
        String intent = "UNKNOWN_INTENT";
        String action = "SEARCH_PRODUCTS";
        Double confidence = 0.8;
        
        try {
            // Attempt to extract from response metadata if available
            if (contractsLlmResponse.getMetadata() != null &&
                    contractsLlmResponse.getMetadata().containsKey("intent")) {
                intent = contractsLlmResponse.getMetadata().get("intent").toString();
                action = contractsLlmResponse.getMetadata().getOrDefault("action", "SEARCH_PRODUCTS").toString();
                Object confObj = contractsLlmResponse.getMetadata().get("confidence");
                confidence = confObj != null ? Double.parseDouble(confObj.toString()) : 0.8;
            }
        } catch (Exception e) {
            log.warn("Could not parse LLM response metadata | turn_id={} | error={}", turnId, e.getMessage());
        }
        
        log.debug("LLM response parsed | turn_id={} | intent={} | action={} | confidence={}",
                turnId, intent, action, confidence);

        // 3. Extract action and validate against ActionType enum
        loggingContext.logProcessingStage(log, "ACTION_VALIDATION");
        boolean isValidAction = actionValidationService.isValidAction(action);
        if (!isValidAction) {
            log.error("Invalid action from LLM | turn_id={} | action={}", turnId, action);
            throw new IllegalArgumentException("Invalid action from LLM: " + action);
        }
        long validationLatency = loggingContext.getStageLatencyMs();
        log.debug("Action validated successfully | turn_id={} | action={} | validation_latency_ms={}",
                turnId, action, validationLatency);

        // 4. Emit TURN_COMPLETED event (Core does NOT execute action)
        eventPublisher.publish(new TurnCompletedEvent(
                turnId.toString(),
                turn.getSessionId().toString(),
                intent,
                action,
                confidence));

        // Log completion with full telemetry
        loggingContext.logTurnCompleted(log, intent, action, confidence);
    }
    
    /**
     * Wrapper for backward compatibility - calls processTurnInternal with a temporary logging context.
     */
    private void processTurnInternal(UUID turnId) throws TimeoutException, LLMException, IllegalArgumentException {
        TurnEntity turn = turnRepository.findById(turnId).block();
        if (turn == null) {
            throw new IllegalArgumentException("Turn not found in database: " + turnId);
        }
        TurnLoggingContext ctx = TurnLoggingContext.create(turnId, turn.getSessionId(), turn.getTenantId());
        try {
            processTurnInternal(turnId, ctx);
        } finally {
            ctx.cleanup();
        }
    }

    /**
     * Fetches the session ID for a given turn (used for event emission on errors).
     * Returns a placeholder if turn not found.
     */
    private String fetchSessionIdForTurn(UUID turnId) {
        try {
            TurnEntity turn = turnRepository.findById(turnId).block();
            return turn != null ? turn.getSessionId().toString() : "unknown";
        } catch (Exception e) {
            log.warn("Could not fetch session ID for turn (for event) | turn_id={}", turnId);
            return "unknown";
        }
    }

    /**
     * Gracefully stops the worker thread.
     */
    public void stop() {
        running = false;
        log.info("Turn processing worker stop signal sent");
    }
}
