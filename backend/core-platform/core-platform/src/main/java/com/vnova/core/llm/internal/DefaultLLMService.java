package com.vnova.core.llm.internal;

import java.time.Instant;
import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeoutException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vnova.ai.config.LlmProperties;
import com.vnova.contracts.llm.LLMAdapter;
import com.vnova.contracts.llm.LLMException;
import com.vnova.contracts.llm.LLMRequest;
import com.vnova.contracts.llm.LLMResponse;
import com.vnova.contracts.llm.LLMService;
import com.vnova.core.execution.service.ExecutionRecorder;
import com.vnova.core.memory.repository.SessionRepository;
import com.vnova.observability.logging.LogConstants;
import reactor.core.Exceptions;
import reactor.core.publisher.Mono;

public class DefaultLLMService implements LLMService {

    private static final Logger log = LoggerFactory.getLogger(DefaultLLMService.class);

    private final LLMAdapter adapter;
    private final LlmProperties llmProperties;
    private final ExecutionRecorder executionRecorder;
    private final ObjectMapper objectMapper;
    private final SessionRepository sessionRepository;

    public DefaultLLMService(LLMAdapter adapter) {
        this(adapter, null, null, null, null);
    }

    public DefaultLLMService(LLMAdapter adapter, LlmProperties llmProperties) {
        this(adapter, llmProperties, null, null, null);
    }

    @Autowired
    public DefaultLLMService(
            LLMAdapter adapter,
            LlmProperties llmProperties,
            ExecutionRecorder executionRecorder,
            ObjectMapper objectMapper,
            SessionRepository sessionRepository) {
        this.adapter = Objects.requireNonNull(adapter, "LLMAdapter must not be null");
        this.llmProperties = llmProperties;
        this.executionRecorder = executionRecorder;
        this.objectMapper = objectMapper;
        this.sessionRepository = sessionRepository;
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
        validateRequest(request);
        applyDeterministicConfiguration(request);
        setMdc(request);

        String providerName = adapter.getProvider().name();
        String executionId = createExecutionId(request);
        TraceRecordingState traceState = startExecutionTrace(executionId, request);
        int promptSize = request.getPrompt().length();
        Instant timestamp = Instant.now();

        log.info("[LLM] Initiating call  | provider={} | promptSize={} | timestamp={} | deterministic={}",
                providerName, promptSize, timestamp, request.isDeterministic());

        long startNanos = System.nanoTime();
        Map<String, String> callerMdc = MDC.getCopyOfContextMap();
        clearMdc();

        return adapter.generateReactive(request)
                .timeout(Duration.ofMillis(getConfiguredTimeoutMs()))
                .map(response -> {
                    restoreMdc(callerMdc);
                    try {
                        long latencyMs = (System.nanoTime() - startNanos) / 1_000_000;
                        MDC.put(LogConstants.LLM_LATENCY_MS, String.valueOf(latencyMs));
                        standardize(response, providerName, latencyMs);
                        recordLLMExecution(executionId, request, response, "SUCCESS", null);
                        completeExecutionTrace(traceState, executionId, "SUCCESS");
                        log.info("[LLM] Call succeeded  | provider={} | latencyMs={} | promptSize={} | tokensUsed={}",
                                providerName, latencyMs, promptSize, formatTokens(response));
                        return response;
                    } finally {
                        clearMdc();
                    }
                })
                .onErrorMap(ex -> {
                    restoreMdc(callerMdc);
                    try {
                        return handleReactiveFailure(executionId, request, providerName, promptSize, startNanos, traceState, ex);
                    } finally {
                        clearMdc();
                    }
                });
    }

    private void standardize(LLMResponse response, String providerName, long latencyMs) {
        if (response == null) {
            throw new LLMException(LLMException.ErrorCode.LLM_UNKNOWN_ERROR, "Adapter returned null response");
        }
        if (response.getContent() == null) {
            response.setContent("");
        }
        if (response.getProviderName() == null || response.getProviderName().isBlank()) {
            response.setProviderName(providerName);
        }
        response.setLatencyMs(latencyMs);
        if (response.getTokenUsage() == null) {
            response.setTokenUsage(LLMResponse.TokenUsage.of(0, 0));
        }
    }

    private static String formatTokens(LLMResponse response) {
        LLMResponse.TokenUsage usage = response.getTokenUsage();
        return usage == null ? "n/a" : String.valueOf(usage.getTotalTokens());
    }

    private void setMdc(LLMRequest request) {
        putIfPresent(LogConstants.SESSION_ID, request.getSessionId());
        putIfPresent(LogConstants.TENANT_ID, request.getTenantId());
        MDC.put(LogConstants.LLM_PROVIDER, adapter.getProvider().name());
        MDC.put(LogConstants.LLM_PROMPT_SIZE, String.valueOf(request.getPrompt().length()));
    }

    private void clearMdc() {
        MDC.remove(LogConstants.SESSION_ID);
        MDC.remove(LogConstants.TENANT_ID);
        MDC.remove(LogConstants.LLM_PROVIDER);
        MDC.remove(LogConstants.LLM_PROMPT_SIZE);
        MDC.remove(LogConstants.LLM_LATENCY_MS);
    }

    private static void putIfPresent(String key, String value) {
        if (value != null && !value.isBlank()) {
            MDC.put(key, value);
        }
    }

    private void restoreMdc(Map<String, String> callerMdc) {
        if (callerMdc != null) {
            MDC.setContextMap(callerMdc);
        } else {
            MDC.clear();
        }
    }

    private void validateRequest(LLMRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("LLMRequest must not be null");
        }
        if (request.getPrompt() == null) {
            throw new IllegalArgumentException("LLMRequest prompt must not be null");
        }
    }

    private void applyDeterministicConfiguration(LLMRequest request) {
        if (llmProperties != null && llmProperties.getDeterministic()
                && request.getSessionId() != null && !request.getSessionId().isEmpty()) {
            long sessionSeed = request.getSessionId().hashCode();
            long promptSeed = request.getPrompt().hashCode();
            request.withDeterministicSeed(sessionSeed ^ promptSeed);
        }
    }

    private long getConfiguredTimeoutMs() {
        if (llmProperties != null && llmProperties.getRequestTimeoutMs() != null) {
            return llmProperties.getRequestTimeoutMs();
        }
        return 30_000L;
    }

    private void recordLLMExecution(
            String executionId,
            LLMRequest request,
            LLMResponse response,
            String status,
            String errorMessage) {
        if (executionRecorder == null || objectMapper == null) {
            return;
        }

        try {
            String inputPayload = objectMapper.writeValueAsString(request);
            String outputPayload = response != null ? objectMapper.writeValueAsString(response) : null;
            executionRecorder.recordStepReactive(
                            executionId,
                            request.getSessionId(),
                            "LLM_ADAPTER",
                            1,
                            "LLM_GENERATION",
                            status,
                            inputPayload,
                            outputPayload,
                            errorMessage)
                    .doOnError(error -> log.warn("Failed to record LLM execution step", error))
                    .subscribe();
        } catch (Exception e) {
            log.warn("Failed to record LLM execution step", e);
        }
    }

    private String createExecutionId(LLMRequest request) {
        String sessionId = request.getSessionId();
        return (sessionId != null && !sessionId.isBlank())
                ? sessionId + "_" + System.currentTimeMillis()
                : "llm_" + System.currentTimeMillis();
    }

    private TraceRecordingState startExecutionTrace(String executionId, LLMRequest request) {
        if (executionRecorder == null || sessionRepository == null) {
            return TraceRecordingState.disabled();
        }

        String sessionId = request.getSessionId();
        if (sessionId == null || sessionId.isBlank()) {
            return TraceRecordingState.disabled();
        }

        try {
            return sessionRepository.findById(java.util.UUID.fromString(sessionId))
                    .filter(session -> session.getTenantId() != null && session.getUserId() != null)
                    .flatMap(session -> executionRecorder
                            .startRecording(executionId, sessionId, session.getTenantId(), session.getUserId())
                            .thenReturn(TraceRecordingState.started()))
                    .switchIfEmpty(Mono.just(TraceRecordingState.disabled()))
                    .onErrorReturn(TraceRecordingState.disabled())
                    .toFuture()
                    .join();
        } catch (Exception e) {
            return TraceRecordingState.disabled();
        }
    }

    private void completeExecutionTrace(TraceRecordingState traceState, String executionId, String status) {
        if (!traceState.started || executionRecorder == null) {
            return;
        }

        try {
            int completedSteps = "SUCCESS".equals(status) ? 1 : 0;
            int failedSteps = "FAILED".equals(status) ? 1 : 0;
            executionRecorder.completeRecording(executionId, 1, completedSteps, failedSteps)
                    .doOnError(error -> log.warn(
                            "Failed to complete execution trace for executionId={}",
                            executionId,
                            error))
                    .subscribe();
        } catch (Exception e) {
            log.warn("Failed to complete execution trace for executionId={}", executionId, e);
        }
    }

    private RuntimeException handleReactiveFailure(
            String executionId,
            LLMRequest request,
            String providerName,
            int promptSize,
            long startNanos,
            TraceRecordingState traceState,
            Throwable throwable) {
        long latencyMs = (System.nanoTime() - startNanos) / 1_000_000;
        MDC.put(LogConstants.LLM_LATENCY_MS, String.valueOf(latencyMs));

        Throwable cause = Exceptions.unwrap(throwable);
        if (cause instanceof TimeoutException || (cause.getCause() instanceof TimeoutException)) {
            long timeoutMs = getConfiguredTimeoutMs();
            recordLLMExecution(executionId, request, null, "FAILED", "Timeout after " + timeoutMs + " ms");
            completeExecutionTrace(traceState, executionId, "FAILED");
            return new LLMException(
                    LLMException.ErrorCode.LLM_TIMEOUT,
                    "LLM call exceeded the configured timeout of " + timeoutMs + " ms",
                    cause);
        }

        if (cause instanceof LLMException llmEx) {
            recordLLMExecution(executionId, request, null, "FAILED", llmEx.getMessage());
            completeExecutionTrace(traceState, executionId, "FAILED");
            log.warn("[LLM] Call failed     | provider={} | errorCode={} | latencyMs={} | message={}",
                    providerName, llmEx.getErrorCode(), latencyMs, llmEx.getMessage());
            return llmEx;
        }

        recordLLMExecution(executionId, request, null, "FAILED", cause.getMessage());
        completeExecutionTrace(traceState, executionId, "FAILED");
        log.error("[LLM] Unexpected error | provider={} | latencyMs={} | promptSize={} | message={}",
                providerName, latencyMs, promptSize, cause.getMessage(), cause);
        return new LLMException(
                LLMException.ErrorCode.LLM_UNKNOWN_ERROR,
                "Unexpected error during LLM call: " + cause.getMessage(),
                cause);
    }

    private RuntimeException unwrap(Throwable throwable) {
        Throwable cause = throwable;
        while (cause instanceof java.util.concurrent.CompletionException && cause.getCause() != null) {
            cause = cause.getCause();
        }
        if (cause instanceof RuntimeException runtimeException) {
            return runtimeException;
        }
        return new RuntimeException(cause);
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
