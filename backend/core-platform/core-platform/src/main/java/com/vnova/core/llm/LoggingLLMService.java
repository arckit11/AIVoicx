package com.vnova.core.llm;

import com.vnova.contracts.llm.*;
import com.vnova.core.logging.ExecutionStepLogger;
import com.vnova.core.resilience.DecisionResolver;
import com.vnova.core.resilience.RecoveryManager;
import com.vnova.core.resilience.FailureType;

import org.springframework.stereotype.Service;

@Service
public class LoggingLLMService implements LLMService {

    private final LLMService delegate; // actual provider
    private final ExecutionStepLogger logger;
    private final DecisionResolver decisionResolver;
    private final RecoveryManager recoveryManager;

    public LoggingLLMService(
            LLMService delegate,
            ExecutionStepLogger logger,
            DecisionResolver decisionResolver,
            RecoveryManager recoveryManager) {

        this.delegate = delegate;
        this.logger = logger;
        this.decisionResolver = decisionResolver;
        this.recoveryManager = recoveryManager;
    }

    @Override
    public LLMResponse generate(LLMRequest request) {

        String executionId = "exec-" + System.currentTimeMillis();
        String sessionId = request.getSessionId() != null ? request.getSessionId() : "session-default";
        String agentId = request.getTenantId() != null ? request.getTenantId() : "agent-default";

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
}
