package com.vnova.core.resilience;

import com.vnova.core.logging.ExecutionStepLogger;
import org.springframework.stereotype.Service;

@Service
public class DecisionResolver {

    private final ExecutionStepLogger logger;

    public DecisionResolver(ExecutionStepLogger logger) {
        this.logger = logger;
    }

    public <T> T resolveWithFallback(
            String executionId,
            String sessionId,
            String agentId,
            int stepNumber,
            String stepName,
            T primaryResult,
            T fallbackResult) {

        if (primaryResult != null) {
            logger.logStep(
                    executionId,
                    sessionId,
                    agentId,
                    stepNumber,
                    stepName + "_PRIMARY_SUCCESS",
                    "SUCCESS",
                    null,
                    primaryResult.toString(),
                    null
            );
            return primaryResult;
        }

        // fallback triggered
        logger.logStep(
                executionId,
                sessionId,
                agentId,
                stepNumber,
                stepName + "_FALLBACK_TRIGGERED",
                "FALLBACK",
                null,
                fallbackResult != null ? fallbackResult.toString() : null,
                "Primary decision failed, fallback used"
        );

        return fallbackResult;
    }

    public boolean shouldApplyFallback(FailureType emptyResponse) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'shouldApplyFallback'");
    }
}