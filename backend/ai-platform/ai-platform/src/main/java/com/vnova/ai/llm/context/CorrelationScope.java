package com.vnova.ai.llm.context;

import com.vnova.ai.llm.support.RequestContext;
import com.vnova.ai.llm.support.RequestContextHolder;

import java.util.Map;

public final class CorrelationScope implements AutoCloseable {

    private final RequestContext previousContext;
    private final Map<String, String> previousMdc;
    private final String correlationId;

    CorrelationScope(RequestContext previousContext, Map<String, String> previousMdc, String correlationId) {
        this.previousContext = previousContext;
        this.previousMdc = previousMdc;
        this.correlationId = correlationId;
    }

    public String correlationId() {
        return correlationId;
    }

    @Override
    public void close() {
        if (previousContext == null) {
            RequestContextHolder.clear();
        } else {
            RequestContextHolder.set(previousContext);
        }
        MdcContextUtil.restore(previousMdc);
    }
}
