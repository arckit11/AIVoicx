package com.vnova.ai.llm.security.sanitization;

import com.vnova.ai.llm.api.LlmRequest;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
public class DefaultPromptSanitizer implements PromptSanitizer {

    private final SensitiveDataDetector detector;
    private final PromptSanitizationPolicy policy;
    private final PromptSecurityEventPublisher eventPublisher;
    private final Clock clock;

    public DefaultPromptSanitizer(
            SensitiveDataDetector detector,
            PromptSanitizationPolicy policy,
            PromptSecurityEventPublisher eventPublisher,
            Clock clock
    ) {
        this.detector = detector;
        this.policy = policy;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    @Override
    public PromptSanitizationResult sanitize(LlmRequest request, String provider, String model) {
        String rawPrompt = request.prompt() == null ? "" : request.prompt();

        if (!policy.enabled()) {
            PromptSanitizationResult bypass = new PromptSanitizationResult(
                    rawPrompt.length(),
                    rawPrompt,
                    Set.of(),
                    SanitizationAction.ALLOW,
                    false
            );
            publishEvent("PROMPT_SANITIZATION_SKIPPED", request, provider, model, bypass);
            return bypass;
        }

        List<SensitiveDataFinding> findings = detector.detect(rawPrompt, request.metadata(), policy);

        if (findings.isEmpty()) {
            PromptSanitizationResult passThrough = new PromptSanitizationResult(
                    rawPrompt.length(),
                    rawPrompt,
                    Set.of(),
                    SanitizationAction.ALLOW,
                    false
            );
            publishEvent("PROMPT_SANITIZED", request, provider, model, passThrough);
            return passThrough;
        }

        SanitizationAction strongestAction = SanitizationAction.ALLOW;
        Set<String> triggeredRules = new LinkedHashSet<>();

        for (SensitiveDataFinding finding : findings) {
            triggeredRules.add(finding.rule().id());
            SanitizationAction configuredAction = policy.actionFor(finding.rule());
            if (configuredAction.strongerThan(strongestAction)) {
                strongestAction = configuredAction;
            }
        }

        boolean blocked = strongestAction == SanitizationAction.BLOCK && policy.strictMode();
        String sanitizedPrompt = sanitizePrompt(rawPrompt, findings);
        SanitizationAction effectiveAction = blocked
                ? SanitizationAction.BLOCK
                : strongestAction == SanitizationAction.BLOCK
                ? SanitizationAction.REDACT
                : strongestAction;

        PromptSanitizationResult result = new PromptSanitizationResult(
                rawPrompt.length(),
                sanitizedPrompt,
                triggeredRules,
                effectiveAction,
                blocked
        );

        publishEvent(blocked ? "PROMPT_BLOCKED" : "PROMPT_SANITIZED", request, provider, model, result);
        return result;
    }

    private String sanitizePrompt(String prompt, List<SensitiveDataFinding> findings) {
        String sanitized = prompt;

        List<SensitiveDataFinding> promptFindings = findings.stream()
                .filter(finding -> finding.location().startsWith("prompt"))
                .sorted(Comparator.comparing(finding -> finding.rule().id()))
                .toList();

        for (SensitiveDataFinding finding : promptFindings) {
            SanitizationRule rule = finding.rule();
            if (rule.pattern() == null) {
                continue;
            }

            SanitizationAction configuredAction = policy.actionFor(rule);
            SanitizationAction appliedAction = configuredAction == SanitizationAction.BLOCK && !policy.strictMode()
                    ? SanitizationAction.REDACT
                    : configuredAction;

            if (appliedAction == SanitizationAction.MASK) {
                sanitized = rule.pattern().matcher(sanitized).replaceAll(rule.replacementToken());
            } else if (appliedAction == SanitizationAction.REDACT || appliedAction == SanitizationAction.BLOCK) {
                sanitized = rule.pattern().matcher(sanitized).replaceAll("[REDACTED]");
            }
        }

        return sanitized;
    }

    private void publishEvent(
            String eventType,
            LlmRequest request,
            String provider,
            String model,
            PromptSanitizationResult result
    ) {
        Instant now = Instant.now(clock);
        PromptSecurityEvent event = PromptSecurityEvent.from(
                eventType,
                request.tenantId(),
                request.sessionId(),
                request.requestId(),
                provider,
                model,
                request.useCase(),
                extractEndpoint(request.metadata()),
                result,
                now
        );
        eventPublisher.publish(event);
    }

    private String extractEndpoint(Map<String, Object> metadata) {
        if (metadata == null) {
            return "unknown";
        }
        return String.valueOf(metadata.getOrDefault("endpoint", "unknown"));
    }
}
