package com.vnova.ai.llm.provider.gemini;

import com.vnova.ai.config.LlmProperties;
import com.vnova.ai.llm.api.LlmClient;
import com.vnova.ai.llm.api.LlmRequest;
import com.vnova.ai.llm.api.LlmResponse;
import com.vnova.ai.llm.audit.LlmAuditService;
import com.vnova.ai.llm.context.CorrelationContextManager;
import com.vnova.ai.llm.context.CorrelationScope;
import com.vnova.ai.llm.observability.events.LlmTraceEmitter;
import com.vnova.ai.llm.observability.events.LlmTraceStage;
import com.vnova.ai.llm.observability.events.LlmTraceStatus;
import com.vnova.ai.llm.observability.logging.LlmLogMetadataMapper;
import com.vnova.ai.llm.observability.logging.LlmSafeLogger;
import com.vnova.ai.llm.observability.logging.LogEventNames;
import com.vnova.ai.llm.security.sanitization.PromptBlockedException;
import com.vnova.ai.llm.security.sanitization.PromptSanitizationResult;
import com.vnova.ai.llm.security.sanitization.PromptSanitizer;
import com.vnova.ai.llm.usage.LlmUsageService;
import java.util.Map;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Component
public class GeminiLlmClient implements LlmClient {

    private final GeminiApiClient geminiApiClient;
    private final GeminiUsageMapper usageMapper;
    private final LlmUsageService llmUsageService;
    private final LlmProperties llmProperties;
    private final PromptSanitizer promptSanitizer;
    private final LlmAuditService llmAuditService;
    private final CorrelationContextManager correlationContextManager;
    private final LlmLogMetadataMapper logMetadataMapper;
    private final LlmSafeLogger llmSafeLogger;
    private final LlmTraceEmitter llmTraceEmitter;

    public GeminiLlmClient(
            GeminiApiClient geminiApiClient,
            GeminiUsageMapper usageMapper,
            LlmUsageService llmUsageService,
            LlmProperties llmProperties,
            PromptSanitizer promptSanitizer,
            LlmAuditService llmAuditService,
            CorrelationContextManager correlationContextManager,
            LlmLogMetadataMapper logMetadataMapper,
            LlmSafeLogger llmSafeLogger,
            LlmTraceEmitter llmTraceEmitter
    ) {
        this.geminiApiClient = geminiApiClient;
        this.usageMapper = usageMapper;
        this.llmUsageService = llmUsageService;
        this.llmProperties = llmProperties;
        this.promptSanitizer = promptSanitizer;
        this.llmAuditService = llmAuditService;
        this.correlationContextManager = correlationContextManager;
        this.logMetadataMapper = logMetadataMapper;
        this.llmSafeLogger = llmSafeLogger;
        this.llmTraceEmitter = llmTraceEmitter;
    }

    @Override
    public Mono<LlmResponse> generateReactive(LlmRequest request) {
        return Mono.defer(() -> {
            String model = request.model() == null || request.model().isBlank()
                    ? llmProperties.getModel()
                    : request.model();
            String provider = provider();
            CorrelationScope scope = correlationContextManager.openScope(request);
            String correlationId = scope.correlationId();
            long flowStartNanos = System.nanoTime();

            logRequestReceived(request, correlationId, provider, model);
            llmTraceEmitter.emit(
                    LlmTraceStage.LLM_REQUEST_RECEIVED,
                    LlmTraceStatus.STARTED,
                    correlationId,
                    request,
                    provider,
                    model,
                    null,
                    null,
                    null,
                    null,
                    false
            );

            return llmAuditService.captureRequestReceivedReactive(request, provider, model)
                    .then(Mono.fromSupplier(() -> promptSanitizer.sanitize(request, provider, model)))
                    .flatMap(sanitizationResult -> handleSanitizedRequest(
                            request,
                            provider,
                            model,
                            correlationId,
                            flowStartNanos,
                            sanitizationResult
                    ))
                    .doFinally(signalType -> scope.close());
        });
    }

    @Override
    public String provider() {
        return "gemini";
    }

    private Mono<LlmResponse> handleSanitizedRequest(
            LlmRequest request,
            String provider,
            String model,
            String correlationId,
            long flowStartNanos,
            PromptSanitizationResult sanitizationResult
    ) {
        logPromptSanitized(request, correlationId, provider, model, sanitizationResult);
        llmTraceEmitter.emit(
                LlmTraceStage.LLM_PROMPT_SANITIZED,
                sanitizationResult.blocked() ? LlmTraceStatus.BLOCKED : LlmTraceStatus.SUCCESS,
                correlationId,
                request,
                provider,
                model,
                sanitizationResult,
                null,
                null,
                null,
                sanitizationResult.blocked()
        );

        return llmAuditService.capturePromptSanitizedReactive(request, provider, model, sanitizationResult)
                .then(sanitizationResult.blocked()
                        ? handleBlockedRequest(request, provider, model, correlationId, flowStartNanos, sanitizationResult)
                        : callProvider(request, provider, model, correlationId, flowStartNanos, sanitizationResult));
    }

    private Mono<LlmResponse> handleBlockedRequest(
            LlmRequest request,
            String provider,
            String model,
            String correlationId,
            long flowStartNanos,
            PromptSanitizationResult sanitizationResult
    ) {
        return llmAuditService.captureRequestBlockedReactive(request, provider, model, sanitizationResult)
                .then(Mono.defer(() -> {
                    llmSafeLogger.warn(logMetadataMapper.map(
                            LogEventNames.LLM_REQUEST_BLOCKED,
                            request,
                            correlationId,
                            provider,
                            model,
                            sanitizationResult,
                            null,
                            elapsedMillis(flowStartNanos),
                            true,
                            LlmTraceStatus.BLOCKED.name(),
                            PromptBlockedException.class.getSimpleName()
                    ));
                    llmTraceEmitter.emit(
                            LlmTraceStage.LLM_REQUEST_BLOCKED,
                            LlmTraceStatus.BLOCKED,
                            correlationId,
                            request,
                            provider,
                            model,
                            sanitizationResult,
                            null,
                            elapsedMillis(flowStartNanos),
                            PromptBlockedException.class.getSimpleName(),
                            true
                    );

                    llmSafeLogger.warn(logMetadataMapper.map(
                            LogEventNames.LLM_FLOW_COMPLETED,
                            request,
                            correlationId,
                            provider,
                            model,
                            sanitizationResult,
                            null,
                            elapsedMillis(flowStartNanos),
                            true,
                            LlmTraceStatus.BLOCKED.name(),
                            null
                    ));
                    llmTraceEmitter.emit(
                            LlmTraceStage.LLM_FLOW_COMPLETED,
                            LlmTraceStatus.BLOCKED,
                            correlationId,
                            request,
                            provider,
                            model,
                            sanitizationResult,
                            null,
                            elapsedMillis(flowStartNanos),
                            null,
                            true
                    );
                    return Mono.<LlmResponse>error(new PromptBlockedException("Prompt blocked by security policy"));
                }));
    }

    private Mono<LlmResponse> callProvider(
            LlmRequest request,
            String provider,
            String model,
            String correlationId,
            long flowStartNanos,
            PromptSanitizationResult sanitizationResult
    ) {
        long providerStartNanos = System.nanoTime();

        return llmAuditService.captureProviderCallStartedReactive(request, provider, model, sanitizationResult)
                .then(Mono.fromRunnable(() -> {
                    llmSafeLogger.info(logMetadataMapper.map(
                            LogEventNames.LLM_PROVIDER_CALL_STARTED,
                            request,
                            correlationId,
                            provider,
                            model,
                            sanitizationResult,
                            null,
                            null,
                            false,
                            LlmTraceStatus.STARTED.name(),
                            null
                    ));
                    llmTraceEmitter.emit(
                            LlmTraceStage.LLM_PROVIDER_CALL_STARTED,
                            LlmTraceStatus.STARTED,
                            correlationId,
                            request,
                            provider,
                            model,
                            sanitizationResult,
                            null,
                            null,
                            null,
                            false
                    );
                }))
                .then(geminiApiClient.generateContentReactive(model, sanitizationResult.sanitizedPrompt(), correlationId))
                .map(raw -> toResponse(provider, model, raw))
                .doOnNext(response -> logProviderCompleted(
                        request,
                        correlationId,
                        provider,
                        model,
                        sanitizationResult,
                        response,
                        providerStartNanos
                ))
                .flatMap(response -> llmUsageService.captureReactive(request, response)
                        .then(Mono.fromRunnable(() -> logUsageRecorded(
                                request,
                                correlationId,
                                provider,
                                model,
                                sanitizationResult,
                                response
                        )))
                        .then(llmAuditService.captureProviderResponseReactive(
                                request,
                                provider,
                                model,
                                sanitizationResult,
                                request.requestId()
                        ))
                        .then(Mono.fromRunnable(() -> logAuditRecorded(
                                request,
                                correlationId,
                                provider,
                                model,
                                sanitizationResult,
                                response
                        )))
                        .then(Mono.fromRunnable(() -> logFlowCompleted(
                                request,
                                correlationId,
                                provider,
                                model,
                                sanitizationResult,
                                response,
                                flowStartNanos
                        )))
                        .thenReturn(response))
                .onErrorResume(ex -> llmAuditService.captureProviderFailureReactive(
                                request,
                                provider,
                                model,
                                sanitizationResult,
                                ex
                        )
                        .then(Mono.fromRunnable(() -> logFailure(
                                request,
                                correlationId,
                                provider,
                                model,
                                sanitizationResult,
                                flowStartNanos,
                                ex
                        )))
                        .onErrorResume(inner -> Mono.empty())
                        .then(Mono.error(ex)));
    }

    private LlmResponse toResponse(String provider, String model, GeminiDtos.GeminiGenerateResponse raw) {
        String text = extractText(raw);
        var usage = usageMapper.map(model, raw.usageMetadata);
        return new LlmResponse(
                provider,
                model,
                text,
                null,
                Map.of(),
                usage,
                raw.responseId
        );
    }

    private void logRequestReceived(LlmRequest request, String correlationId, String provider, String model) {
        llmSafeLogger.info(logMetadataMapper.map(
                LogEventNames.LLM_REQUEST_RECEIVED,
                request,
                correlationId,
                provider,
                model,
                null,
                null,
                null,
                false,
                LlmTraceStatus.STARTED.name(),
                null
        ));
    }

    private void logPromptSanitized(
            LlmRequest request,
            String correlationId,
            String provider,
            String model,
            PromptSanitizationResult sanitizationResult
    ) {
        llmSafeLogger.info(logMetadataMapper.map(
                LogEventNames.LLM_PROMPT_SANITIZED,
                request,
                correlationId,
                provider,
                model,
                sanitizationResult,
                null,
                null,
                sanitizationResult.blocked(),
                sanitizationResult.blocked() ? LlmTraceStatus.BLOCKED.name() : LlmTraceStatus.SUCCESS.name(),
                null
        ));
    }

    private void logProviderCompleted(
            LlmRequest request,
            String correlationId,
            String provider,
            String model,
            PromptSanitizationResult sanitizationResult,
            LlmResponse response,
            long providerStartNanos
    ) {
        long providerLatencyMs = elapsedMillis(providerStartNanos);
        llmSafeLogger.info(logMetadataMapper.map(
                LogEventNames.LLM_PROVIDER_CALL_COMPLETED,
                request,
                correlationId,
                provider,
                model,
                sanitizationResult,
                response,
                providerLatencyMs,
                false,
                LlmTraceStatus.SUCCESS.name(),
                null
        ));
        llmTraceEmitter.emit(
                LlmTraceStage.LLM_PROVIDER_CALL_COMPLETED,
                LlmTraceStatus.SUCCESS,
                correlationId,
                request,
                provider,
                model,
                sanitizationResult,
                response,
                providerLatencyMs,
                null,
                false
        );
    }

    private void logUsageRecorded(
            LlmRequest request,
            String correlationId,
            String provider,
            String model,
            PromptSanitizationResult sanitizationResult,
            LlmResponse response
    ) {
        llmSafeLogger.info(logMetadataMapper.map(
                LogEventNames.LLM_USAGE_RECORDED,
                request,
                correlationId,
                provider,
                model,
                sanitizationResult,
                response,
                null,
                false,
                LlmTraceStatus.SUCCESS.name(),
                null
        ));
        llmTraceEmitter.emit(
                LlmTraceStage.LLM_USAGE_RECORDED,
                LlmTraceStatus.SUCCESS,
                correlationId,
                request,
                provider,
                model,
                sanitizationResult,
                response,
                null,
                null,
                false
        );
    }

    private void logAuditRecorded(
            LlmRequest request,
            String correlationId,
            String provider,
            String model,
            PromptSanitizationResult sanitizationResult,
            LlmResponse response
    ) {
        llmSafeLogger.info(logMetadataMapper.map(
                LogEventNames.LLM_AUDIT_RECORDED,
                request,
                correlationId,
                provider,
                model,
                sanitizationResult,
                response,
                null,
                false,
                LlmTraceStatus.SUCCESS.name(),
                null
        ));
        llmTraceEmitter.emit(
                LlmTraceStage.LLM_AUDIT_RECORDED,
                LlmTraceStatus.SUCCESS,
                correlationId,
                request,
                provider,
                model,
                sanitizationResult,
                response,
                null,
                null,
                false
        );
    }

    private void logFlowCompleted(
            LlmRequest request,
            String correlationId,
            String provider,
            String model,
            PromptSanitizationResult sanitizationResult,
            LlmResponse response,
            long flowStartNanos
    ) {
        long flowLatencyMs = elapsedMillis(flowStartNanos);
        llmSafeLogger.info(logMetadataMapper.map(
                LogEventNames.LLM_FLOW_COMPLETED,
                request,
                correlationId,
                provider,
                model,
                sanitizationResult,
                response,
                flowLatencyMs,
                false,
                LlmTraceStatus.SUCCESS.name(),
                null
        ));
        llmTraceEmitter.emit(
                LlmTraceStage.LLM_FLOW_COMPLETED,
                LlmTraceStatus.SUCCESS,
                correlationId,
                request,
                provider,
                model,
                sanitizationResult,
                response,
                flowLatencyMs,
                null,
                false
        );
    }

    private void logFailure(
            LlmRequest request,
            String correlationId,
            String provider,
            String model,
            PromptSanitizationResult sanitizationResult,
            long flowStartNanos,
            Throwable ex
    ) {
        String errorCode = ex.getClass().getSimpleName();
        long flowLatencyMs = elapsedMillis(flowStartNanos);

        llmSafeLogger.error(logMetadataMapper.map(
                LogEventNames.LLM_PROVIDER_CALL_FAILED,
                request,
                correlationId,
                provider,
                model,
                sanitizationResult,
                null,
                flowLatencyMs,
                false,
                LlmTraceStatus.FAILED.name(),
                errorCode
        ), ex);
        llmTraceEmitter.emit(
                LlmTraceStage.LLM_PROVIDER_CALL_FAILED,
                LlmTraceStatus.FAILED,
                correlationId,
                request,
                provider,
                model,
                sanitizationResult,
                null,
                flowLatencyMs,
                errorCode,
                false
        );

        llmSafeLogger.error(logMetadataMapper.map(
                LogEventNames.LLM_FLOW_COMPLETED,
                request,
                correlationId,
                provider,
                model,
                sanitizationResult,
                null,
                flowLatencyMs,
                false,
                LlmTraceStatus.FAILED.name(),
                errorCode
        ), ex);
        llmTraceEmitter.emit(
                LlmTraceStage.LLM_FLOW_COMPLETED,
                LlmTraceStatus.FAILED,
                correlationId,
                request,
                provider,
                model,
                sanitizationResult,
                null,
                flowLatencyMs,
                errorCode,
                false
        );
    }

    private String extractText(GeminiDtos.GeminiGenerateResponse raw) {
        if (raw == null || raw.candidates == null || raw.candidates.isEmpty()) {
            return "";
        }
        GeminiDtos.Candidate candidate = raw.candidates.get(0);
        if (candidate.content == null || candidate.content.parts == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (GeminiDtos.Part part : candidate.content.parts) {
            if (part.text != null) {
                sb.append(part.text);
            }
        }
        return sb.toString();
    }

    private long elapsedMillis(long startNanos) {
        return Math.max(0L, (System.nanoTime() - startNanos) / 1_000_000L);
    }
}
