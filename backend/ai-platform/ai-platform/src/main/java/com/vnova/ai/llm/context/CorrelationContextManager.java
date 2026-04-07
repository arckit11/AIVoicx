package com.vnova.ai.llm.context;

import com.vnova.ai.llm.api.LlmRequest;
import com.vnova.ai.llm.support.RequestContext;
import com.vnova.ai.llm.support.RequestContextHolder;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class CorrelationContextManager {

    private final CorrelationIdGenerator correlationIdGenerator;

    public CorrelationContextManager(CorrelationIdGenerator correlationIdGenerator) {
        this.correlationIdGenerator = correlationIdGenerator;
    }

    public CorrelationScope openScope(LlmRequest request) {
        RequestContext previousContext = RequestContextHolder.get();
        Map<String, String> previousMdc = MdcContextUtil.snapshot();

        String correlationId = resolveCorrelationId(request, previousContext, previousMdc);

        RequestContext context = new RequestContext(
                valueOrFallback(request.tenantId(), previousContext != null ? previousContext.tenantId() : null),
                valueOrFallback(request.sessionId(), previousContext != null ? previousContext.sessionId() : null),
                valueOrFallback(request.requestId(), previousContext != null ? previousContext.requestId() : null),
                extractEndpoint(request.metadata(), previousContext),
                valueOrFallback(request.useCase(), previousContext != null ? previousContext.useCase() : null),
                correlationId
        );

        RequestContextHolder.set(context);
        MdcContextUtil.putRequestContext(context);

        return new CorrelationScope(previousContext, previousMdc, correlationId);
    }

    private String resolveCorrelationId(
            LlmRequest request,
            RequestContext previousContext,
            Map<String, String> previousMdc
    ) {
        if (previousContext != null && !isBlank(previousContext.correlationId())) {
            return previousContext.correlationId();
        }

        String mdcCorrelation = previousMdc == null ? null : previousMdc.get(MdcContextUtil.CORRELATION_ID);
        if (!isBlank(mdcCorrelation)) {
            return mdcCorrelation;
        }

        String metadataCorrelation = extractCorrelationIdFromMetadata(request.metadata());
        if (!isBlank(metadataCorrelation)) {
            return metadataCorrelation;
        }

        return correlationIdGenerator.generate();
    }

    private String extractCorrelationIdFromMetadata(Map<String, Object> metadata) {
        if (metadata == null || metadata.isEmpty()) {
            return null;
        }

        Object correlationId = metadata.get("correlationId");
        if (correlationId == null) {
            correlationId = metadata.get("correlation_id");
        }
        if (correlationId == null) {
            correlationId = metadata.get("x-correlation-id");
        }
        return correlationId == null ? null : String.valueOf(correlationId);
    }

    private String extractEndpoint(Map<String, Object> metadata, RequestContext previousContext) {
        if (metadata != null && metadata.containsKey("endpoint")) {
            return String.valueOf(metadata.get("endpoint"));
        }
        return previousContext == null ? "unknown" : valueOrFallback(previousContext.endpoint(), "unknown");
    }

    private String valueOrFallback(String primary, String fallback) {
        return isBlank(primary) ? fallback : primary;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
