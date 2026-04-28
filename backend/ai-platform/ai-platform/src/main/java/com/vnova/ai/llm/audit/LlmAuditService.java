package com.vnova.ai.llm.audit;

import com.vnova.ai.llm.api.LlmRequest;
import com.vnova.ai.llm.context.MdcContextUtil;
import com.vnova.ai.llm.security.SecretRedactionUtil;
import com.vnova.ai.llm.security.sanitization.PromptSanitizationResult;
import com.vnova.ai.llm.security.sanitization.SanitizationAction;
import com.vnova.ai.llm.support.RequestContext;
import com.vnova.ai.llm.support.RequestContextHolder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import java.time.Clock;
import java.time.Instant;
import java.util.concurrent.CompletionException;
import java.util.Map;
import reactor.core.publisher.Mono;

@Service
public class LlmAuditService {

    private static final Logger log = LoggerFactory.getLogger(LlmAuditService.class);

    private final LlmAuditRepository repository;
    private final LlmAuditEventPublisher eventPublisher;
    private final AuditPayloadHasher payloadHasher;
    private final Clock clock;

    public LlmAuditService(
            LlmAuditRepository repository,
            LlmAuditEventPublisher eventPublisher,
            AuditPayloadHasher payloadHasher,
            Clock clock
    ) {
        this.repository = repository;
        this.eventPublisher = eventPublisher;
        this.payloadHasher = payloadHasher;
        this.clock = clock;
    }

    public Mono<Void> captureRequestReceivedReactive(LlmRequest request, String provider, String model) {
        return appendReactive(request, provider, model, LlmAuditStatus.REQUEST_RECEIVED, false, null, null, null, null, null);
    }

    public Mono<Void> capturePromptSanitizedReactive(
            LlmRequest request,
            String provider,
            String model,
            PromptSanitizationResult sanitizationResult
    ) {
        return appendReactive(
                request,
                provider,
                model,
                LlmAuditStatus.PROMPT_SANITIZED,
                sanitizationResult.blocked(),
                sanitizationResult,
                null,
                null,
                null,
                null
        );
    }

    public Mono<Void> captureRequestBlockedReactive(
            LlmRequest request,
            String provider,
            String model,
            PromptSanitizationResult sanitizationResult
    ) {
        return appendReactive(
                request,
                provider,
                model,
                LlmAuditStatus.REQUEST_BLOCKED,
                true,
                sanitizationResult,
                null,
                null,
                null,
                null
        );
    }

    public Mono<Void> captureProviderCallStartedReactive(
            LlmRequest request,
            String provider,
            String model,
            PromptSanitizationResult sanitizationResult
    ) {
        return appendReactive(
                request,
                provider,
                model,
                LlmAuditStatus.PROVIDER_CALL_STARTED,
                false,
                sanitizationResult,
                null,
                null,
                null,
                null
        );
    }

    public Mono<Void> captureProviderResponseReactive(
            LlmRequest request,
            String provider,
            String model,
            PromptSanitizationResult sanitizationResult,
            String tokenUsageReference
    ) {
        return appendReactive(
                request,
                provider,
                model,
                LlmAuditStatus.PROVIDER_RESPONSE_RECEIVED,
                false,
                sanitizationResult,
                tokenUsageReference,
                null,
                null,
                null
        );
    }

    public Mono<Void> captureProviderFailureReactive(
            LlmRequest request,
            String provider,
            String model,
            PromptSanitizationResult sanitizationResult,
            Throwable error
    ) {
        return appendReactive(
                request,
                provider,
                model,
                LlmAuditStatus.PROVIDER_FAILURE,
                false,
                sanitizationResult,
                null,
                error != null ? error.getClass().getSimpleName() : null,
                error != null ? SecretRedactionUtil.redactErrorMessage(error.getMessage()) : null,
                null
        );
    }

    @SuppressWarnings("null")
    private Mono<Void> appendReactive(
            LlmRequest request,
            String provider,
            String model,
            LlmAuditStatus status,
            boolean blocked,
            PromptSanitizationResult sanitizationResult,
            String tokenUsageReference,
            String errorType,
            String errorMessage,
            Instant eventTimestamp
    ) {
        String sanitizationAction = sanitizationResult == null
                ? SanitizationAction.ALLOW.name()
                : sanitizationResult.actionTaken().name();
        String sanitizationRules = sanitizationResult == null || sanitizationResult.triggeredRules().isEmpty()
                ? "none"
                : String.join(",", sanitizationResult.triggeredRules());

        String sanitizedPrompt = null;
        String promptHash = null;

        if (sanitizationResult != null) {
            promptHash = payloadHasher.sha256(sanitizationResult.sanitizedPrompt());
            if (!sanitizationResult.blocked()) {
                sanitizedPrompt = truncate(sanitizationResult.sanitizedPrompt(), 4000);
            }
        }

        LlmAuditRecord record = LlmAuditRecord.from(
                request.tenantId(),
                request.sessionId(),
                request.requestId(),
                resolveCorrelationId(request),
                provider,
                model,
                request.useCase(),
                extractEndpoint(request.metadata()),
                status,
                blocked,
                sanitizationAction,
                sanitizationRules,
                sanitizedPrompt,
                promptHash,
                tokenUsageReference,
                errorType,
                truncate(errorMessage, 500),
                eventTimestamp == null ? Instant.now(clock) : eventTimestamp
        );

        return Mono.defer(() -> repository.save(record))
                .onErrorResume(ex -> {
                    log.error(
                            "LLM_AUDIT_PERSIST_FAILURE tenant={} request={} status={} reason={}",
                            request.tenantId(),
                            request.requestId(),
                            status,
                            SecretRedactionUtil.redactErrorMessage(ex.getMessage())
                    );
                    return Mono.empty();
                })
                .flatMap(saved -> Mono.fromRunnable(() -> eventPublisher.publish(LlmAuditEvent.from(saved)))
                        .onErrorResume(ex -> {
                            log.error(
                                    "LLM_AUDIT_EVENT_PUBLISH_FAILURE auditId={} request={} reason={}",
                                    saved.getAuditId(),
                                    request.requestId(),
                                    SecretRedactionUtil.redactErrorMessage(ex.getMessage())
                            );
                            return Mono.empty();
                        }))
                .then();
    }

    public void captureRequestReceived(LlmRequest request, String provider, String model) {
        joinReactive(captureRequestReceivedReactive(request, provider, model));
    }

    public void capturePromptSanitized(
            LlmRequest request,
            String provider,
            String model,
            PromptSanitizationResult sanitizationResult
    ) {
        joinReactive(capturePromptSanitizedReactive(request, provider, model, sanitizationResult));
    }

    public void captureRequestBlocked(
            LlmRequest request,
            String provider,
            String model,
            PromptSanitizationResult sanitizationResult
    ) {
        joinReactive(captureRequestBlockedReactive(request, provider, model, sanitizationResult));
    }

    public void captureProviderCallStarted(
            LlmRequest request,
            String provider,
            String model,
            PromptSanitizationResult sanitizationResult
    ) {
        joinReactive(captureProviderCallStartedReactive(request, provider, model, sanitizationResult));
    }

    public void captureProviderResponse(
            LlmRequest request,
            String provider,
            String model,
            PromptSanitizationResult sanitizationResult,
            String tokenUsageReference
    ) {
        joinReactive(captureProviderResponseReactive(request, provider, model, sanitizationResult, tokenUsageReference));
    }

    public void captureProviderFailure(
            LlmRequest request,
            String provider,
            String model,
            PromptSanitizationResult sanitizationResult,
            Throwable error
    ) {
        joinReactive(captureProviderFailureReactive(request, provider, model, sanitizationResult, error));
    }

    private String extractEndpoint(Map<String, Object> metadata) {
        if (metadata == null) {
            return "unknown";
        }
        return String.valueOf(metadata.getOrDefault("endpoint", "unknown"));
    }

    private String resolveCorrelationId(LlmRequest request) {
        RequestContext context = RequestContextHolder.get();
        if (context != null && context.correlationId() != null && !context.correlationId().isBlank()) {
            return context.correlationId();
        }

        String mdcCorrelationId = MdcContextUtil.currentCorrelationId();
        if (mdcCorrelationId != null && !mdcCorrelationId.isBlank()) {
            return mdcCorrelationId;
        }

        if (request.metadata() != null) {
            Object correlationId = request.metadata().get("correlationId");
            if (correlationId == null) {
                correlationId = request.metadata().get("correlation_id");
            }
            if (correlationId != null) {
                return String.valueOf(correlationId);
            }
        }

        return request.requestId();
    }

    private String truncate(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        if (value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }

    private void joinReactive(Mono<Void> operation) {
        try {
            operation.toFuture().join();
        } catch (CompletionException ex) {
            if (ex.getCause() instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            throw ex;
        }
    }
}
