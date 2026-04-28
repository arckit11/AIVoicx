package com.vnova.core.turn.service;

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
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.TimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.stereotype.Component;
import reactor.core.Exceptions;
import reactor.core.publisher.Mono;

/**
 * Background worker that continuously processes queued turns.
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

    @Override
    public void afterPropertiesSet() {
        Thread workerThread = new Thread(this::processQueueContinuously, WORKER_THREAD_NAME);
        workerThread.setDaemon(false);
        workerThread.start();
        log.info("Turn processing worker started on thread: {}", WORKER_THREAD_NAME);
    }

    private void processQueueContinuously() {
        while (running) {
            try {
                UUID turnId = queueService.takeTurn();
                log.debug("Processing worker received turn from queue | turn_id={}", turnId);

                processTurnWithRetry(turnId, 0)
                        .onErrorResume(error -> {
                            log.error("Unexpected error in reactive turn processing | turn_id={} | error={}",
                                    turnId, error.getMessage(), error);
                            return Mono.empty();
                        })
                        .toFuture()
                        .join();

            } catch (InterruptedException e) {
                log.warn("Turn processing worker interrupted | thread={}", Thread.currentThread().getName());
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                log.error("Unexpected error in turn processing worker | error={}", e.getMessage(), e);
            }
        }
        log.info("Turn processing worker stopped");
    }

    private Mono<Void> processTurnWithRetry(UUID turnId, int retryCount) {
        return turnRepository.findById(turnId)
                .switchIfEmpty(Mono.error(new IllegalArgumentException("Turn not found in database: " + turnId)))
                .flatMap(turn -> {
                    TurnLoggingContext loggingContext = TurnLoggingContext.create(
                            turnId,
                            turn.getSessionId(),
                            turn.getTenantId());
                    loggingContext.logTurnProcessingStart(log);

                    return processTurnInternal(turn, loggingContext)
                            .onErrorResume(error -> handleTurnError(turnId, retryCount, error, loggingContext, turn))
                            .doFinally(signalType -> loggingContext.cleanup());
                })
                .onErrorResume(error -> handleTurnError(turnId, retryCount, error, null, null));
    }

    private Mono<Void> processTurnInternal(TurnEntity turn, TurnLoggingContext loggingContext) {
        UUID turnId = turn.getTurnId();

        loggingContext.logProcessingStage(log, "TURN_FETCH");
        log.debug("Turn fetched from database | turn_id={} | session_id={}",
                turnId, turn.getSessionId());

        loggingContext.logProcessingStage(log, "LLM_EXECUTION");
        LLMRequest llmRequest = new LLMRequest();
        llmRequest.setPrompt(
                "Process the following user input and respond with JSON containing intent, action, and confidence: "
                        + turn.getInputContent());
        llmRequest.setSessionId(turn.getSessionId().toString());
        llmRequest.setTenantId(turn.getTenantId().toString());

        return llmService.generateReactive(llmRequest)
                .map(response -> {
                    long llmLatency = loggingContext.getStageLatencyMs();
                    log.debug("LLM response received | turn_id={} | latency_ms={} | provider={}",
                            turnId, llmLatency, response.getProviderName());
                    return response;
                })
                .map(this::parseLlmResult)
                .flatMap(result -> validateAndPublish(turn, loggingContext, result));
    }

    private Mono<Void> validateAndPublish(
            TurnEntity turn,
            TurnLoggingContext loggingContext,
            ParsedLlmResult result) {
        UUID turnId = turn.getTurnId();

        log.debug("LLM response parsed | turn_id={} | intent={} | action={} | confidence={}",
                turnId, result.intent(), result.action(), result.confidence());

        loggingContext.logProcessingStage(log, "ACTION_VALIDATION");
        boolean isValidAction = actionValidationService.isValidAction(result.action());
        if (!isValidAction) {
            log.error("Invalid action from LLM | turn_id={} | action={}", turnId, result.action());
            return Mono.error(new IllegalArgumentException("Invalid action from LLM: " + result.action()));
        }

        long validationLatency = loggingContext.getStageLatencyMs();
        log.debug("Action validated successfully | turn_id={} | action={} | validation_latency_ms={}",
                turnId, result.action(), validationLatency);

        eventPublisher.publish(new TurnCompletedEvent(
                turnId.toString(),
                turn.getSessionId().toString(),
                result.intent(),
                result.action(),
                result.confidence()));

        loggingContext.logTurnCompleted(log, result.intent(), result.action(), result.confidence());
        return Mono.empty();
    }

    private Mono<Void> handleTurnError(
            UUID turnId,
            int retryCount,
            Throwable error,
            TurnLoggingContext loggingContext,
            TurnEntity turn) {
        Throwable unwrapped = Exceptions.unwrap(error);

        if (isTransient(unwrapped)) {
            return handleTransientError(turnId, retryCount, unwrapped, loggingContext, turn);
        }

        String failureReason;
        if (unwrapped instanceof IllegalArgumentException || unwrapped instanceof IllegalStateException) {
            failureReason = "VALIDATION_ERROR";
        } else {
            failureReason = "UNEXPECTED_ERROR";
        }

        return handlePermanentError(turnId, failureReason, unwrapped.getMessage(), loggingContext, turn);
    }

    private Mono<Void> handleTransientError(
            UUID turnId,
            int retryCount,
            Throwable error,
            TurnLoggingContext loggingContext,
            TurnEntity turn) {
        if (retryCount < MAX_RETRIES) {
            if (loggingContext != null) {
                loggingContext.logRetryAttempt(log, retryCount + 1, MAX_RETRIES, error.getMessage());
            } else {
                log.warn("Turn processing failed (transient), retrying | turn_id={} | retry={}/{} | error={}",
                        turnId, retryCount + 1, MAX_RETRIES, error.getMessage());
            }

            long backoffMs = 1000L * (long) Math.pow(2, retryCount);
            return Mono.delay(Duration.ofMillis(backoffMs))
                    .then(processTurnWithRetry(turnId, retryCount + 1));
        }

        return handlePermanentError(
                turnId,
                "MAX_RETRIES_EXCEEDED",
                "Turn processing failed after " + MAX_RETRIES + " retries: " + error.getMessage(),
                loggingContext,
                turn);
    }

    private Mono<Void> handlePermanentError(
            UUID turnId,
            String failureReason,
            String errorMessage,
            TurnLoggingContext loggingContext,
            TurnEntity turn) {
        if (loggingContext != null) {
            loggingContext.logTurnFailed(log, failureReason, errorMessage, 0);
        } else if (turn != null) {
            TurnLoggingContext fallbackContext = TurnLoggingContext.createWithFallbacks(
                    turnId,
                    turn.getSessionId(),
                    turn.getTenantId());
            try {
                fallbackContext.logTurnFailed(log, failureReason, errorMessage, 0);
            } finally {
                fallbackContext.cleanup();
            }
        } else {
            log.error("Turn not found and failed | turn_id={} | failure_reason={} | error={}",
                    turnId, failureReason, errorMessage);
        }

        String sessionId = turn != null && turn.getSessionId() != null
                ? turn.getSessionId().toString()
                : "unknown";
        eventPublisher.publish(new TurnFailedEvent(
                turnId.toString(),
                sessionId,
                failureReason,
                errorMessage));
        return Mono.empty();
    }

    private boolean isTransient(Throwable error) {
        return error instanceof TimeoutException || error instanceof LLMException;
    }

    private ParsedLlmResult parseLlmResult(LLMResponse response) {
        String intent = "UNKNOWN_INTENT";
        String action = "SEARCH_PRODUCTS";
        double confidence = 0.8;

        try {
            if (response.getMetadata() != null && response.getMetadata().containsKey("intent")) {
                intent = response.getMetadata().get("intent").toString();
                action = response.getMetadata().getOrDefault("action", "SEARCH_PRODUCTS").toString();
                Object confidenceValue = response.getMetadata().get("confidence");
                confidence = confidenceValue != null ? Double.parseDouble(confidenceValue.toString()) : 0.8;
            }
        } catch (Exception e) {
            log.warn("Could not parse LLM response metadata | error={}", e.getMessage());
        }

        return new ParsedLlmResult(intent, action, confidence);
    }

    public void stop() {
        running = false;
        log.info("Turn processing worker stop signal sent");
    }

    private record ParsedLlmResult(String intent, String action, double confidence) {
    }
}
