package com.vnova.ai.llm.context;

import com.vnova.ai.llm.support.RequestContext;
import org.slf4j.MDC;

import java.util.HashMap;
import java.util.Map;

public final class MdcContextUtil {

    public static final String CORRELATION_ID = "correlationId";
    public static final String REQUEST_ID = "requestId";
    public static final String SESSION_ID = "sessionId";
    public static final String TENANT_ID = "tenantId";
    public static final String ENDPOINT = "endpoint";
    public static final String USE_CASE = "useCase";

    private MdcContextUtil() {
    }

    public static void putRequestContext(RequestContext context) {
        putIfPresent(CORRELATION_ID, context.correlationId());
        putIfPresent(REQUEST_ID, context.requestId());
        putIfPresent(SESSION_ID, context.sessionId());
        putIfPresent(TENANT_ID, context.tenantId());
        putIfPresent(ENDPOINT, context.endpoint());
        putIfPresent(USE_CASE, context.useCase());
    }

    public static String currentCorrelationId() {
        return MDC.get(CORRELATION_ID);
    }

    public static Map<String, String> snapshot() {
        Map<String, String> current = MDC.getCopyOfContextMap();
        return current == null ? null : new HashMap<>(current);
    }

    public static void restore(Map<String, String> snapshot) {
        if (snapshot == null || snapshot.isEmpty()) {
            MDC.clear();
            return;
        }
        MDC.setContextMap(snapshot);
    }

    private static void putIfPresent(String key, String value) {
        if (value == null || value.isBlank()) {
            MDC.remove(key);
            return;
        }
        MDC.put(key, value);
    }
}
