package com.vnova.ai.llm.context;

import com.vnova.ai.llm.api.LlmRequest;
import com.vnova.ai.llm.support.RequestContext;
import com.vnova.ai.llm.support.RequestContextHolder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class CorrelationContextManagerTest {

    @AfterEach
    void cleanup() {
        RequestContextHolder.clear();
        MDC.clear();
    }

    @Test
    void reusesCorrelationIdFromMetadataWhenPresent() {
        CorrelationContextManager manager = new CorrelationContextManager(() -> "generated-correlation");

        LlmRequest request = new LlmRequest(
                "tenant-1",
                "session-1",
                "request-1",
                "intent_detection",
                "gemini-2.5-flash",
                "hello",
                Map.of("endpoint", "/ai/intent", "correlationId", "corr-from-metadata")
        );

        try (CorrelationScope scope = manager.openScope(request)) {
            assertThat(scope.correlationId()).isEqualTo("corr-from-metadata");
            RequestContext context = RequestContextHolder.get();
            assertThat(context.correlationId()).isEqualTo("corr-from-metadata");
            assertThat(MDC.get(MdcContextUtil.CORRELATION_ID)).isEqualTo("corr-from-metadata");
        }

        assertThat(RequestContextHolder.get()).isNull();
        assertThat(MDC.get(MdcContextUtil.CORRELATION_ID)).isNull();
    }

    @Test
    void generatesCorrelationIdWhenMissing() {
        CorrelationContextManager manager = new CorrelationContextManager(() -> "generated-correlation");

        LlmRequest request = new LlmRequest(
                "tenant-1",
                "session-1",
                "request-1",
                "intent_detection",
                "gemini-2.5-flash",
                "hello",
                Map.of("endpoint", "/ai/intent")
        );

        try (CorrelationScope scope = manager.openScope(request)) {
            assertThat(scope.correlationId()).isEqualTo("generated-correlation");
            assertThat(RequestContextHolder.get().correlationId()).isEqualTo("generated-correlation");
            assertThat(MDC.get(MdcContextUtil.CORRELATION_ID)).isEqualTo("generated-correlation");
        }
    }

    @Test
    void restoresPreviousContextAndMdcOnClose() {
        RequestContext previous = new RequestContext(
                "tenant-prev",
                "session-prev",
                "request-prev",
                "/prev",
                "prev-use-case",
                "prev-correlation"
        );
        RequestContextHolder.set(previous);
        MDC.put(MdcContextUtil.CORRELATION_ID, "prev-correlation");

        CorrelationContextManager manager = new CorrelationContextManager(() -> "generated-correlation");

        LlmRequest request = new LlmRequest(
                "tenant-1",
                "session-1",
                "request-1",
                "intent_detection",
                "gemini-2.5-flash",
                "hello",
                Map.of("endpoint", "/ai/intent")
        );

        try (CorrelationScope ignored = manager.openScope(request)) {
            assertThat(RequestContextHolder.get().correlationId()).isEqualTo("prev-correlation");
        }

        assertThat(RequestContextHolder.get()).isEqualTo(previous);
        assertThat(MDC.get(MdcContextUtil.CORRELATION_ID)).isEqualTo("prev-correlation");
    }
}
