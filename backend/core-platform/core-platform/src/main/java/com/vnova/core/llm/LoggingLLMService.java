package com.vnova.core.llm;

import com.vnova.contracts.llm.LLMRequest;
import com.vnova.contracts.llm.LLMResponse;
import com.vnova.contracts.llm.LLMService;
import com.vnova.core.execution.service.ExecutionRecorder;
import com.vnova.core.logging.ExecutionStepLogger;
import com.vnova.core.memory.repository.SessionRepository;
import com.vnova.core.resilience.DecisionResolver;
import com.vnova.core.resilience.FailureType;
import com.vnova.core.resilience.RecoveryManager;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.util.concurrent.CompletableFuture;
import org.springframework.stereotype.Service;
import reactor.core.Exceptions;
import reactor.core.publisher.Mono;

@Service
public class LoggingLLMService implements LLMService {

    private final LLMService delegate;
    private final ExecutionStepLogger logger;
    private final ExecutionRecorder executionRecorder;
    private final SessionRepository sessionRepository;
    private final DecisionResolver decisionResolver;
    private final RecoveryManager recoveryManager;

    public LoggingLLMService(
            LLMService delegate,
            ExecutionStepLogger logger,
            ExecutionRecorder executionRecorder,
            SessionRepository sessionRepository,
            DecisionResolver decisionResolver,
            RecoveryManager recoveryManager) {
        this.delegate = delegate;
        this.logger = logger;
        this.executionRecorder = executionRecorder;
        this.sessionRepository = sessionRepository;
        this.decisionResolver = decisionResolver;
        this.recoveryManager = recoveryManager;
    }

    @Override
    public LLMResponse generate(LLMRequest request) {
        try {
            return generateReactive(request).toFuture().join();
        } catch (RuntimeException ex) {
            throw unwrap(ex);
        }
    }

    @Override
    public CompletableFuture<LLMResponse> generateAsync(LLMRequest request) {
        return generateReactive(request).toFuture();
    }

    @Override
    public Mono<LLMResponse> generateReactive(LLMRequest request) {
        String executionId = "exec-" + System.currentTimeMillis();
        String sessionId = request.getSessionId() != null ? request.getSessionId() : "session-default";
        String agentId = request.getTenantId() != null ? request.getTenantId() : "agent-default";
        TraceRecordingState traceState = startExecutionTrace(executionId, request);

        return logger.logStepReactive(executionId, sessionId, agentId, 1, "LLM_REQUEST", "STARTED",
                        request.getPrompt(), null, null)
                .then(delegate.generateReactive(request))
                .flatMap(response -> handleSuccess(executionId, sessionId, agentId, traceState, response))
                .onErrorResume(ex -> handleFailure(
                        executionId,
                        sessionId,
                        agentId,
                        traceState,
                        request,
                        unwrapToException(ex)));
    }

    private Mono<LLMResponse> handleSuccess(
            String executionId,
            String sessionId,
            String agentId,
            TraceRecordingState traceState,
            LLMResponse response) {
        if (response == null || response.getContent() == null || response.getContent().isEmpty()) {
            return logger.logStepReactive(
                            executionId,
                            sessionId,
                            agentId,
                            2,
                            "FALLBACK",
                            "TRIGGERED",
                            null,
                            null,
                            "Empty response detected")
                    .then(decisionResolver.resolveWithFallbackReactive(
                            executionId,
                            sessionId,
                            agentId,
                            3,
                            "LLM_RESPONSE",
                            null,
                            buildEmptyFallbackResponse(response)))
                    .doOnSuccess(ignored -> completeExecutionTrace(traceState, executionId, "SUCCESS", 3));
        }

        return logger.logStepReactive(
                        executionId,
                        sessionId,
                        agentId,
                        2,
                        "LLM_RESPONSE",
                        "SUCCESS",
                        null,
                        response.getContent(),
                        null)
                .thenReturn(response)
                .doOnSuccess(ignored -> completeExecutionTrace(traceState, executionId, "SUCCESS", 2));
    }

    private Mono<LLMResponse> handleFailure(
            String executionId,
            String sessionId,
            String agentId,
            TraceRecordingState traceState,
            LLMRequest request,
            Exception exception) {
        FailureType failureType = classifyFailure(exception);

        return logger.logStepReactive(
                        executionId,
                        sessionId,
                        agentId,
                        2,
                        "ERROR",
                        "FAILED",
                        request.getPrompt(),
                        null,
                        exception.getMessage())
                .then(recoveryManager.recoverReactive(executionId, failureType, request, exception))
                .flatMap(recovered -> logger.logStepReactive(
                                executionId,
                                sessionId,
                                agentId,
                                3,
                                "RECOVERY",
                                "COMPLETED",
                                null,
                                recovered.getContent(),
                                null)
                        .thenReturn(recovered))
                .doOnSuccess(ignored -> completeExecutionTrace(traceState, executionId, "FAILED", 3));
    }

    private LLMResponse buildEmptyFallbackResponse(LLMResponse originalResponse) {
        if (!decisionResolver.shouldApplyFallback(FailureType.EMPTY_RESPONSE)) {
            return originalResponse;
        }

        LLMResponse fallback = new LLMResponse();
        fallback.setContent("Sorry, I couldn't process that. Please try again.");
        return fallback;
    }

    private FailureType classifyFailure(Exception ex) {
        if (ex instanceof SocketTimeoutException) {
            return FailureType.TIMEOUT;
        }
        if (ex instanceof UnknownHostException) {
            return FailureType.NETWORK_ERROR;
        }
        if (ex.getMessage() != null && ex.getMessage().contains("rate limit")) {
            return FailureType.RATE_LIMIT;
        }
        return FailureType.UNKNOWN;
    }

    private TraceRecordingState startExecutionTrace(String executionId, LLMRequest request) {
        if (executionRecorder == null || sessionRepository == null || request == null) {
            return TraceRecordingState.disabled();
        }

        String sessionId = request.getSessionId();
        if (sessionId == null || sessionId.isBlank()) {
            return TraceRecordingState.disabled();
        }

        try {
            return sessionRepository.findById(java.util.UUID.fromString(sessionId))
                    .filter(session -> session.getTenantId() != null && session.getUserId() != null)
                    .flatMap(session -> executionRecorder.startRecording(
                                    executionId,
                                    sessionId,
                                    session.getTenantId(),
                                    session.getUserId())
                            .thenReturn(TraceRecordingState.started()))
                    .switchIfEmpty(Mono.just(TraceRecordingState.disabled()))
                    .onErrorReturn(TraceRecordingState.disabled())
                    .toFuture()
                    .join();
        } catch (Exception ignored) {
            return TraceRecordingState.disabled();
        }
    }

    private void completeExecutionTrace(
            TraceRecordingState traceState,
            String executionId,
            String status,
            int totalSteps) {
        if (!traceState.started || executionRecorder == null) {
            return;
        }

        int completedSteps = "SUCCESS".equals(status) ? totalSteps : Math.max(totalSteps - 1, 0);
        int failedSteps = "FAILED".equals(status) ? 1 : 0;

        try {
            executionRecorder.completeRecording(executionId, totalSteps, completedSteps, failedSteps)
                    .subscribe();
        } catch (Exception ignored) {
        }
    }

    private RuntimeException unwrap(Throwable throwable) {
        Throwable current = throwable;
        while (current instanceof java.util.concurrent.CompletionException && current.getCause() != null) {
            current = current.getCause();
        }
        if (current instanceof RuntimeException runtimeException) {
            return runtimeException;
        }
        return new RuntimeException(current);
    }

    private Exception unwrapToException(Throwable throwable) {
        Throwable current = Exceptions.unwrap(throwable);
        if (current instanceof Exception exception) {
            return exception;
        }
        return new RuntimeException(current);
    }

    private static final class TraceRecordingState {
        private final boolean started;

        private TraceRecordingState(boolean started) {
            this.started = started;
        }

        private static TraceRecordingState started() {
            return new TraceRecordingState(true);
        }

        private static TraceRecordingState disabled() {
            return new TraceRecordingState(false);
        }
    }
}
