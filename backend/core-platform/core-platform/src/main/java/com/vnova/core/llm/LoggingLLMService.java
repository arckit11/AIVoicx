package com.vnova.core.llm;

import com.vnova.contracts.llm.*;
import com.vnova.core.execution.entity.ExecutionTraceEntity;
import com.vnova.core.execution.service.ExecutionRecorder;
import com.vnova.core.logging.ExecutionStepLogger;
import com.vnova.core.memory.entity.SessionEntity;
import com.vnova.core.memory.repository.SessionRepository;
import com.vnova.core.resilience.DecisionResolver;
import com.vnova.core.resilience.RecoveryManager;
import com.vnova.core.resilience.FailureType;

import org.springframework.stereotype.Service;

@Service
public class LoggingLLMService implements LLMService {

    private final LLMService delegate; // actual provider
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

        String executionId = "exec-" + System.currentTimeMillis();
        String sessionId = request.getSessionId() != null ? request.getSessionId() : "session-default";
        String agentId = request.getTenantId() != null ? request.getTenantId() : "agent-default";
        TraceRecordingState traceState = startExecutionTrace(executionId, request);

        int step = 1;

        try {
            // 🔹 Log request
            logger.logStep(
                    executionId,
                    sessionId,
                    agentId,
                    step++,
                    "LLM_REQUEST",
                    "STARTED",
                    request.getPrompt(),
                    null,
                    null
            );

            // 🔹 Call LLM
            LLMResponse response = delegate.generate(request);

            // 🔹 Use DecisionResolver for fallback decision
            if (response == null || response.getContent() == null || response.getContent().isEmpty()) {

                logger.logStep(
                        executionId,
                        sessionId,
                        agentId,
                        step++,
                        "FALLBACK",
                        "TRIGGERED",
                        null,
                        null,
                        "Empty response detected"
                );

                // Use DecisionResolver to decide on fallback strategy
                boolean shouldFallback = decisionResolver.shouldApplyFallback(FailureType.EMPTY_RESPONSE);
                
                if (shouldFallback) {
                    response = new LLMResponse();
                    response.setContent("Sorry, I couldn't process that. Please try again.");
                }
            }

            // 🔹 Log success
            logger.logStep(
                    executionId,
                    sessionId,
                    agentId,
                    step++,
                    "LLM_RESPONSE",
                    "SUCCESS",
                    null,
                    response.getContent(),
                    null
            );

            completeExecutionTrace(traceState, executionId, "SUCCESS", step - 1);
            return response;

        } catch (Exception ex) {

            // 🔹 Classify failure type
            FailureType failureType = classifyFailure(ex);

            // 🔹 Log error
            logger.logStep(
                    executionId,
                    sessionId,
                    agentId,
                    step++,
                    "ERROR",
                    "FAILED",
                    request.getPrompt(),
                    null,
                    ex.getMessage()
            );

            // 🔹 Use RecoveryManager for actual recovery
            LLMResponse recovered = recoveryManager.recover(
                    executionId,
                    failureType,
                    request,
                    ex
            );

            logger.logStep(
                    executionId,
                    sessionId,
                    agentId,
                    step++,
                    "RECOVERY",
                    "COMPLETED",
                    null,
                    recovered.getContent(),
                    null
            );

            completeExecutionTrace(traceState, executionId, "FAILED", step - 1);
            return recovered;
        }
    }

    /**
     * Classify the exception into a FailureType
     */
    private FailureType classifyFailure(Exception ex) {
        if (ex instanceof java.net.SocketTimeoutException) {
            return FailureType.TIMEOUT;
        } else if (ex instanceof java.net.UnknownHostException) {
            return FailureType.NETWORK_ERROR;
        } else if (ex.getMessage() != null && ex.getMessage().contains("rate limit")) {
            return FailureType.RATE_LIMIT;
        } else {
            return FailureType.UNKNOWN;
        }
    }
<<<<<<< HEAD
=======

    private TraceRecordingState startExecutionTrace(String executionId, LLMRequest request) {
        if (executionRecorder == null || sessionRepository == null || request == null) {
            return TraceRecordingState.disabled();
        }

        String sessionId = request.getSessionId();
        if (sessionId == null || sessionId.isBlank()) {
            return TraceRecordingState.disabled();
        }

        try {
            SessionEntity session = sessionRepository.findById(java.util.UUID.fromString(sessionId)).block();
            if (session == null || session.getTenantId() == null || session.getUserId() == null) {
                return TraceRecordingState.disabled();
            }

            executionRecorder.startRecording(
                    executionId,
                    sessionId,
                    session.getTenantId(),
                    session.getUserId()).block();

            return TraceRecordingState.started();
        } catch (IllegalArgumentException e) {
            return TraceRecordingState.disabled();
        } catch (Exception e) {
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
            ExecutionTraceEntity trace = executionRecorder
                    .completeRecording(executionId, totalSteps, completedSteps, failedSteps)
                    .block();
        } catch (Exception ignored) {
            // Best-effort tracing must not break the main request flow.
        }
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
>>>>>>> 77c99e444cde58a59a2e89cba274d3f421f4dad7
}
