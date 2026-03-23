package com.vnova.core.resilience;

import com.vnova.contracts.llm.LLMRequest;
import com.vnova.contracts.llm.LLMResponse;
import com.vnova.core.logging.ExecutionStepLogger;
import org.springframework.stereotype.Service;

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
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'recover'");
    }
}