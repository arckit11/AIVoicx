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
import java.util.Map;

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

    public void captureRequestReceived(LlmRequest request, String provider, String model) {
        append(request, provider, model, LlmAuditStatus.REQUEST_RECEIVED, false, null, null, null, null, null);
    }

    public void capturePromptSanitized(
            LlmRequest request,
            String provider,
            String model,
            PromptSanitizationResult sanitizationResult
    ) {
        append(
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

    public void captureRequestBlocked(
            LlmRequest request,
            String provider,
            String model,
            PromptSanitizationResult sanitizationResult
    ) {
        append(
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

    public void captureProviderCallStarted(
            LlmRequest request,
            String provider,
            String model,
            PromptSanitizationResult sanitizationResult
    ) {
        append(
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

    public void captureProviderResponse(
            LlmRequest request,
            String provider,
            String model,
            PromptSanitizationResult sanitizationResult,
            String tokenUsageReference
    ) {
        append(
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

    public void captureProviderFailure(
            LlmRequest request,
            String provider,
            String model,
            PromptSanitizationResult sanitizationResult,
            Throwable error
    ) {
        append(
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
    private void append(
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

        try {
            repository.save(record);
        } catch (RuntimeException ex) {
            log.error(
                    "LLM_AUDIT_PERSIST_FAILURE tenant={} request={} status={} reason={}",
                    request.tenantId(),
                    request.requestId(),
                    status,
                    SecretRedactionUtil.redactErrorMessage(ex.getMessage())
            );
            return;
        }

        try {
            eventPublisher.publish(LlmAuditEvent.from(record));
        } catch (RuntimeException ex) {
            log.error(
                    "LLM_AUDIT_EVENT_PUBLISH_FAILURE auditId={} request={} reason={}",
                    record.getAuditId(),
                    request.requestId(),
                    SecretRedactionUtil.redactErrorMessage(ex.getMessage())
            );
        }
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
}
