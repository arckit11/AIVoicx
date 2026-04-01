package com.vnova.ai.llm.observability.events;

import com.vnova.ai.llm.api.LlmRequest;
import com.vnova.ai.llm.api.LlmResponse;
import com.vnova.ai.llm.security.SecretRedactionUtil;
import com.vnova.ai.llm.security.sanitization.PromptSanitizationResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class LlmTraceEmitter {

    private static final Logger log = LoggerFactory.getLogger(LlmTraceEmitter.class);

    private final LlmTraceEventFactory traceEventFactory;
    private final LlmTraceEventPublisher traceEventPublisher;

    public LlmTraceEmitter(
            LlmTraceEventFactory traceEventFactory,
            LlmTraceEventPublisher traceEventPublisher
    ) {
        this.traceEventFactory = traceEventFactory;
        this.traceEventPublisher = traceEventPublisher;
    }

    public LlmTraceEvent emit(
            LlmTraceStage stage,
            LlmTraceStatus status,
            String correlationId,
            LlmRequest request,
            String provider,
            String model,
            PromptSanitizationResult sanitizationResult,
            LlmResponse response,
            Long latencyMs,
            String errorCode,
            boolean blockedFlag
    ) {
        LlmTraceEvent event = traceEventFactory.create(
                stage,
                status,
                correlationId,
                request,
                provider,
                model,
                sanitizationResult,
                response,
                latencyMs,
                errorCode,
                blockedFlag
        );

        try {
            traceEventPublisher.publish(event);
        } catch (RuntimeException ex) {
            log.error(
                    "LLM_TRACE_PUBLISH_FAILURE request={} stage={} reason={}",
                    request.requestId(),
                    stage,
                    SecretRedactionUtil.redactErrorMessage(ex.getMessage())
            );
        }

        return event;
    }
}
