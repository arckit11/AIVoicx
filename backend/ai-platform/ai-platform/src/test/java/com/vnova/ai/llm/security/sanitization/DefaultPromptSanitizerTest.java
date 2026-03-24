package com.vnova.ai.llm.security.sanitization;

import com.vnova.ai.llm.api.LlmRequest;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class DefaultPromptSanitizerTest {

    @Test
    void nonSensitivePrompt_passesThroughUnchanged() {
        CapturingPublisher publisher = new CapturingPublisher();
        DefaultPromptSanitizer sanitizer = sanitizer(false, publisher, Map.of());

        LlmRequest request = new LlmRequest(
                "tenant-1",
                "session-1",
                "request-1",
                "intent_detection",
                "gemini-2.5-flash",
                "What is the weather today?",
                Map.of("endpoint", "/ai/intent")
        );

        PromptSanitizationResult result = sanitizer.sanitize(request, "gemini", "gemini-2.5-flash");

        assertThat(result.sanitizedPrompt()).isEqualTo("What is the weather today?");
        assertThat(result.actionTaken()).isEqualTo(SanitizationAction.ALLOW);
        assertThat(result.triggeredRules()).isEmpty();
        assertThat(result.blocked()).isFalse();
        assertThat(publisher.events).hasSize(1);
        assertThat(publisher.events.getFirst().eventType()).isEqualTo("PROMPT_SANITIZED");
    }

    @Test
    void sensitiveValues_areMaskedOrRedactedByDefaultPolicy() {
        CapturingPublisher publisher = new CapturingPublisher();
        DefaultPromptSanitizer sanitizer = sanitizer(false, publisher, Map.of());

        LlmRequest request = new LlmRequest(
                "tenant-1",
                "session-1",
                "request-2",
                "entity_extraction",
                "gemini-2.5-flash",
                "Contact john@example.com at +1 202-555-0188 password=abc123 card 4111 1111 1111 1111",
                Map.of("endpoint", "/ai/extract")
        );

        PromptSanitizationResult result = sanitizer.sanitize(request, "gemini", "gemini-2.5-flash");

        assertThat(result.blocked()).isFalse();
        assertThat(result.triggeredRules()).contains("email", "phone", "password", "card_number");
        assertThat(result.sanitizedPrompt()).contains("[MASKED:EMAIL]");
        assertThat(result.sanitizedPrompt()).contains("[MASKED:PHONE]");
        assertThat(result.sanitizedPrompt()).contains("[REDACTED]");
        assertThat(result.sanitizedPrompt()).doesNotContain("john@example.com");
        assertThat(result.sanitizedPrompt()).doesNotContain("abc123");
        assertThat(result.sanitizedPrompt()).doesNotContain("4111 1111 1111 1111");
    }

    @Test
    void strictMode_blocksWhenBlockRuleIsTriggered() {
        CapturingPublisher publisher = new CapturingPublisher();
        DefaultPromptSanitizer sanitizer = sanitizer(true, publisher, Map.of());

        LlmRequest request = new LlmRequest(
                "tenant-1",
                "session-1",
                "request-3",
                "intent_detection",
                "gemini-2.5-flash",
                "Authorization: Bearer secret-token-123",
                Map.of("endpoint", "/ai/intent")
        );

        PromptSanitizationResult result = sanitizer.sanitize(request, "gemini", "gemini-2.5-flash");

        assertThat(result.blocked()).isTrue();
        assertThat(result.actionTaken()).isEqualTo(SanitizationAction.BLOCK);
        assertThat(result.triggeredRules()).contains("bearer_token");
        assertThat(result.sanitizedPrompt()).doesNotContain("secret-token-123");
        assertThat(publisher.events.getFirst().eventType()).isEqualTo("PROMPT_BLOCKED");
    }

    @Test
    void securityEvent_neverContainsRawSecretValues() {
        CapturingPublisher publisher = new CapturingPublisher();
        DefaultPromptSanitizer sanitizer = sanitizer(false, publisher, Map.of());

        String secret = "Bearer super-secret-token";
        LlmRequest request = new LlmRequest(
                "tenant-1",
                "session-1",
                "request-4",
                "intent_detection",
                "gemini-2.5-flash",
                "Please process " + secret,
                Map.of("endpoint", "/ai/intent")
        );

        sanitizer.sanitize(request, "gemini", "gemini-2.5-flash");

        PromptSecurityEvent event = publisher.events.getFirst();
        assertThat(event.toString()).doesNotContain(secret);
        assertThat(event.triggeredRules()).contains("bearer_token");
    }

    private DefaultPromptSanitizer sanitizer(
            boolean strictMode,
            CapturingPublisher publisher,
            Map<String, SanitizationAction> ruleOverrides
    ) {
        PromptSanitizationProperties properties = new PromptSanitizationProperties();
        properties.setStrictMode(strictMode);
        properties.setRuleActions(new HashMap<>(ruleOverrides));

        PromptSanitizationPolicy policy = new DefaultPromptSanitizationPolicy(properties);

        return new DefaultPromptSanitizer(
                new RegexSensitiveDataDetector(),
                policy,
                publisher,
                Clock.fixed(Instant.parse("2026-03-09T12:00:00Z"), ZoneOffset.UTC)
        );
    }

    private static class CapturingPublisher implements PromptSecurityEventPublisher {
        private final List<PromptSecurityEvent> events = new ArrayList<>();

        @Override
        public void publish(PromptSecurityEvent event) {
            events.add(event);
        }
    }
}
