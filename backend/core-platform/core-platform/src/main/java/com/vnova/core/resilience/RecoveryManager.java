package com.vnova.core.resilience;

import com.vnova.contracts.llm.LLMRequest;
import com.vnova.contracts.llm.LLMResponse;
import com.vnova.core.logging.ExecutionStepLogger;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.function.Supplier;

@Service
public class RecoveryManager {

    private final ExecutionStepLogger logger;

    public RecoveryManager(ExecutionStepLogger logger) {
        this.logger = logger;
    }

    public <T> T executeWithRecovery(
            String executionId,
            String sessionId,
            String agentId,
            int stepNumber,
            String stepName,
            Supplier<T> action,
            int maxRetries,
            FailureType failureType) {

        int attempt = 0;

        while (attempt <= maxRetries) {
            try {
                attempt++;

                logger.logStep(
                        executionId,
                        sessionId,
                        agentId,
                        stepNumber,
                        stepName + "_ATTEMPT_" + attempt,
                        "RUNNING",
                        null,
                        null,
                        null
                );

                T result = action.get();

                logger.logStep(
                        executionId,
                        sessionId,
                        agentId,
                        stepNumber,
                        stepName + "_SUCCESS",
                        "SUCCESS",
                        null,
                        result != null ? result.toString() : null,
                        null
                );

                return result;

            } catch (Exception e) {

                logger.logStep(
                        executionId,
                        sessionId,
                        agentId,
                        stepNumber,
                        stepName + "_FAILED_ATTEMPT_" + attempt,
                        "FAILED",
                        null,
                        null,
                        e.getMessage()
                );

                if (failureType == FailureType.PERMANENT || attempt > maxRetries) {
                    throw e;
                }
            }
        }

        return null;
    }

    public LLMResponse recover(String executionId, FailureType failureType, LLMRequest request, Exception ex) {
        String sessionId = request != null && request.getSessionId() != null
                ? request.getSessionId()
                : "session-default";
        String agentId = request != null && request.getTenantId() != null
                ? request.getTenantId()
                : "agent-default";
        RecoveryAction recoveryAction = determineRecoveryAction(failureType);

        logger.logStep(
                executionId,
                sessionId,
                agentId,
                1,
                "RECOVERY_DECISION",
                "RUNNING",
                request != null ? request.getPrompt() : null,
                null,
                ex != null ? ex.getMessage() : null
        );

        LLMResponse response = new LLMResponse();
        response.setProviderName("system-fallback");
        response.setModel("recovery-default");
        response.setMetadata(Map.of(
                "recoveryAction", recoveryAction.name(),
                "failureType", failureType != null ? failureType.name() : "UNKNOWN"));

        switch (recoveryAction) {
            case RETURN_PARTIAL_RESPONSE ->
                    response.setContent("Partial results are available, but some steps could not be completed.");
            case RETURN_SAFE_FALLBACK, RETRY_PRIMARY ->
                    response.setContent("Sorry, I couldn't process that. Please try again.");
            case FAIL_FAST ->
                    response.setContent("Sorry, that request could not be completed.");
        }

        logger.logStep(
                executionId,
                sessionId,
                agentId,
                2,
                "RECOVERY_DECISION",
                "COMPLETED",
                null,
                response.getContent(),
                null
        );

        return response;
    }

    RecoveryAction determineRecoveryAction(FailureType failureType) {
        if (failureType == null) {
            return RecoveryAction.RETURN_SAFE_FALLBACK;
        }

        return switch (failureType) {
            case EMPTY_RESPONSE -> RecoveryAction.RETURN_PARTIAL_RESPONSE;
            case TIMEOUT, NETWORK_ERROR, RATE_LIMIT, TRANSIENT, UNKNOWN -> RecoveryAction.RETURN_SAFE_FALLBACK;
            case PERMANENT -> RecoveryAction.FAIL_FAST;
        };
    }
}
