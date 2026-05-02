package com.vnova.core.turn.service;

import java.util.Locale;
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
import com.vnova.core.events.PlatformEventDispatcher;
import com.vnova.core.events.TurnCompletedEvent;
import com.vnova.core.events.TurnFailedEvent;
import com.vnova.core.turn.entity.TurnEntity;
import com.vnova.core.turn.logging.TurnLoggingContext;
import com.vnova.core.turn.repository.TurnRepository;
import com.vnova.observability.event.EventIdGenerator;
import com.vnova.observability.event.EventTimeProvider;

@Component
public class TurnProcessingWorker implements InitializingBean {

    private static final Logger log = LoggerFactory.getLogger(TurnProcessingWorker.class);

    private static final int MAX_RETRIES = 2;
    private static final String WORKER_THREAD_NAME = "VNova-Turn-Processor";

    private final QueueService queueService;
    private final TurnRepository turnRepository;
    private final LLMService llmService;
    private final ActionValidationService actionValidationService;
    private final PlatformEventDispatcher eventDispatcher;
    private final EventIdGenerator idGenerator;
    private final EventTimeProvider timeProvider;

    private volatile boolean running = true;

    public TurnProcessingWorker(
            QueueService queueService,
            TurnRepository turnRepository,
            LLMService llmService,
            ActionValidationService actionValidationService,
            PlatformEventDispatcher eventDispatcher,
            EventIdGenerator idGenerator,
            EventTimeProvider timeProvider) {
        this.queueService = queueService;
        this.turnRepository = turnRepository;
        this.llmService = llmService;
        this.actionValidationService = actionValidationService;
        this.eventDispatcher = eventDispatcher;
        this.idGenerator = idGenerator;
        this.timeProvider = timeProvider;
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
                processTurnWithRetry(turnId, 0);
            } catch (InterruptedException e) {
                log.warn("Turn processing worker interrupted");
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                log.error("Unexpected error in turn processing worker | error={}", e.getMessage(), e);
            }
        }
        log.info("Turn processing worker stopped");
    }

    private void processTurnWithRetry(UUID turnId, int retryCount) {
        TurnLoggingContext loggingContext = null;
        try {
            TurnEntity turn = turnRepository.findById(turnId).block();
            if (turn == null) {
                log.error("Turn not found for processing | turn_id={}", turnId);
                return;
            }
            loggingContext = TurnLoggingContext.create(turnId, turn.getSessionId(), turn.getTenantId());
            loggingContext.logTurnProcessingStart(log);
            processTurnInternal(turnId, loggingContext);
        } catch (TimeoutException | LLMException e) {
            handleTransientError(turnId, retryCount, e, loggingContext);
        } catch (IllegalArgumentException | IllegalStateException e) {
            handlePermanentError(turnId, "VALIDATION_ERROR", e.getMessage(), loggingContext);
        } catch (Exception e) {
            handlePermanentError(turnId, "UNEXPECTED_ERROR", e.getMessage(), loggingContext);
        } finally {
            if (loggingContext != null) {
                loggingContext.cleanup();
            }
        }
    }

    private void handleTransientError(UUID turnId, int retryCount, Exception e, TurnLoggingContext loggingContext) {
        if (retryCount < MAX_RETRIES) {
            if (loggingContext != null) {
                loggingContext.logRetryAttempt(log, retryCount + 1, MAX_RETRIES, e.getMessage());
            }
            try {
                Thread.sleep(1000L * (long) Math.pow(2, retryCount));
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                return;
            }
            processTurnWithRetry(turnId, retryCount + 1);
        } else {
            handlePermanentError(turnId, "MAX_RETRIES_EXCEEDED", e.getMessage(), loggingContext);
        }
    }

    private void handlePermanentError(UUID turnId, String failureReason, String errorMessage, TurnLoggingContext loggingContext) {
        if (loggingContext != null) {
            loggingContext.logTurnFailed(log, failureReason, errorMessage, 0);
        }

        TurnEntity turn = turnRepository.findById(turnId).block();
        eventDispatcher.publish(ctx -> new TurnFailedEvent(
                turnId.toString(),
                ctx,
                failureReason,
                errorMessage,
                idGenerator,
                timeProvider)).block();
    }

    private void processTurnInternal(UUID turnId, TurnLoggingContext loggingContext) throws TimeoutException, LLMException {
        TurnEntity turn = turnRepository.findById(turnId).block();
        if (turn == null) {
            throw new IllegalArgumentException("Turn not found");
        }

        LLMRequest llmRequest = new LLMRequest();
        llmRequest.setPrompt("Process input: " + turn.getInputContent());
        llmRequest.setSessionId(turn.getSessionId().toString());
        llmRequest.setTenantId(turn.getTenantId().toString());

        LLMResponse response = llmService.generate(llmRequest);

        String intent = "UNKNOWN_INTENT";
        String rawAction = "CATALOG_SEARCH";
        double confidence = 0.8;

        if (response.getMetadata() != null) {
            intent = String.valueOf(response.getMetadata().getOrDefault("intent", "UNKNOWN_INTENT"));
            rawAction = String.valueOf(response.getMetadata().getOrDefault("action", "CATALOG_SEARCH"));
            Object conf = response.getMetadata().get("confidence");
            if (conf != null) {
                confidence = Double.parseDouble(conf.toString());
            }
        }

        String action = normalizeAction(rawAction);
        if (!actionValidationService.isValidAction(action)) {
            throw new IllegalArgumentException("Invalid action: " + action);
        }

        final String finalIntent = intent;
        final String finalAction = action;
        final double finalConfidence = confidence;

        eventDispatcher.publish(ctx -> new TurnCompletedEvent(
                turnId.toString(),
                ctx.withCorrelationId(turn.getCorrelationId() != null ? turn.getCorrelationId().toString() : turnId.toString())
                        .withTenantId(turn.getTenantId().toString())
                        .withSessionId(turn.getSessionId().toString()),
                finalIntent,
                finalAction,
                finalConfidence,
                idGenerator,
                timeProvider)).block();

        loggingContext.logTurnCompleted(log, finalIntent, finalAction, finalConfidence);
    }

    private String normalizeAction(String action) {
        if (action == null || action.isBlank()) {
            return "CATALOG_SEARCH";
        }
        String normalized = action.trim().replace('-', '_').replace(' ', '_').toUpperCase(Locale.ROOT);
        if ("SEARCH_PRODUCTS".equals(normalized)) {
            return "CATALOG_SEARCH";
        }
        return normalized;
    }

    public void stop() {
        running = false;
    }
}
