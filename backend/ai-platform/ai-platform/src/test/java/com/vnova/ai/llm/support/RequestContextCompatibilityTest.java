package com.vnova.ai.llm.support;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RequestContextCompatibilityTest {

    @Test
    void fiveArgConstructorRemainsBackwardCompatible() {
        RequestContext context = new RequestContext(
                "tenant-1",
                "session-1",
                "request-1",
                "/ai/intent",
                "intent_detection"
        );

        assertThat(context.tenantId()).isEqualTo("tenant-1");
        assertThat(context.sessionId()).isEqualTo("session-1");
        assertThat(context.requestId()).isEqualTo("request-1");
        assertThat(context.endpoint()).isEqualTo("/ai/intent");
        assertThat(context.useCase()).isEqualTo("intent_detection");
        assertThat(context.correlationId()).isNull();
    }
}
