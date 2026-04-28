package com.vnova.core.resilience;

import com.vnova.contracts.llm.LLMRequest;
import com.vnova.contracts.llm.LLMResponse;
import com.vnova.core.logging.ExecutionStepLogger;
import java.util.Map;
import java.util.function.Supplier;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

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

    public <T> Mono<T> executeWithRecoveryReactive(
            String executionId,
            String sessionId,
            String agentId,
            int stepNumber,
            String stepName,
            Supplier<Mono<T>> action,
            int maxRetries,
            FailureType failureType) {

        return executeWithRecoveryAttempt(
                executionId,
                sessionId,
                agentId,
                stepNumber,
                stepName,
                action,
                maxRetries,
                failureType,
                1);
    }

    public LLMResponse recover(String executionId, FailureType failureType, LLMRequest request, Exception ex) {
        try {
            return recoverReactive(executionId, failureType, request, ex).toFuture().join();
        } catch (RuntimeException runtimeException) {
            throw runtimeException;
        }
    }

    public Mono<LLMResponse> recoverReactive(
            String executionId,
            FailureType failureType,
            LLMRequest request,
            Exception ex) {
        String sessionId = request != null && request.getSessionId() != null
                ? request.getSessionId()
                : "session-default";
        String agentId = request != null && request.getTenantId() != null
                ? request.getTenantId()
                : "agent-default";
        RecoveryAction recoveryAction = determineRecoveryAction(failureType);

        return logger.logStepReactive(
                        executionId,
                        sessionId,
                        agentId,
                        1,
                        "RECOVERY_DECISION",
                        "RUNNING",
                        request != null ? request.getPrompt() : null,
                        null,
                        ex != null ? ex.getMessage() : null)
                .then(Mono.fromSupplier(() -> buildRecoveryResponse(recoveryAction, failureType)))
                .flatMap(response -> logger.logStepReactive(
                                executionId,
                                sessionId,
                                agentId,
                                2,
                                "RECOVERY_DECISION",
                                "COMPLETED",
                                null,
                                response.getContent(),
                                null)
                        .thenReturn(response));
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

    private LLMResponse buildRecoveryResponse(RecoveryAction recoveryAction, FailureType failureType) {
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
        return response;
    }

    private <T> Mono<T> executeWithRecoveryAttempt(
            String executionId,
            String sessionId,
            String agentId,
            int stepNumber,
            String stepName,
            Supplier<Mono<T>> action,
            int maxRetries,
            FailureType failureType,
            int attempt) {
        return logger.logStepReactive(
                        executionId,
                        sessionId,
                        agentId,
                        stepNumber,
                        stepName + "_ATTEMPT_" + attempt,
                        "RUNNING",
                        null,
                        null,
                        null)
                .then(Mono.defer(action))
                .flatMap(result -> logger.logStepReactive(
                                executionId,
                                sessionId,
                                agentId,
                                stepNumber,
                                stepName + "_SUCCESS",
                                "SUCCESS",
                                null,
                                result != null ? result.toString() : null,
                                null)
                        .thenReturn(result))
                .onErrorResume(error -> logger.logStepReactive(
                                executionId,
                                sessionId,
                                agentId,
                                stepNumber,
                                stepName + "_FAILED_ATTEMPT_" + attempt,
                                "FAILED",
                                null,
                                null,
                                error.getMessage())
                        .then(Mono.defer(() -> {
                            if (failureType == FailureType.PERMANENT || attempt > maxRetries) {
                                return Mono.error(error);
                            }
                            return executeWithRecoveryAttempt(
                                    executionId,
                                    sessionId,
                                    agentId,
                                    stepNumber,
                                    stepName,
                                    action,
                                    maxRetries,
                                    failureType,
                                    attempt + 1);
                        })));
    }
}
