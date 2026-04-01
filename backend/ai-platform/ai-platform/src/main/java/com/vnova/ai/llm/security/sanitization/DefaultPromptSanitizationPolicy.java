package com.vnova.ai.llm.security.sanitization;

import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class DefaultPromptSanitizationPolicy implements PromptSanitizationPolicy {

    private final PromptSanitizationProperties properties;

    public DefaultPromptSanitizationPolicy(PromptSanitizationProperties properties) {
        this.properties = properties;
    }

    @Override
    public SanitizationAction actionFor(SanitizationRule rule) {
        if (rule == null) {
            return properties.getDefaultAction();
        }

        Map<String, SanitizationAction> overrides = properties.getRuleActions();
        if (overrides != null) {
            SanitizationAction override = overrides.get(rule.id());
            if (override == null) {
                override = overrides.get(rule.id().toLowerCase(Locale.ROOT));
            }
            if (override != null) {
                return override;
            }
        }

        if (rule.defaultAction() != null) {
            return rule.defaultAction();
        }
        return properties.getDefaultAction();
    }

    @Override
    public Set<String> sensitiveFieldNames() {
        if (properties.getSensitiveFieldNames() == null) {
            return Set.of();
        }
        return properties.getSensitiveFieldNames().stream()
                .filter(v -> v != null && !v.isBlank())
                .map(v -> v.toLowerCase(Locale.ROOT))
                .collect(Collectors.toSet());
    }

    @Override
    public boolean strictMode() {
        return properties.isStrictMode();
    }

    @Override
    public boolean enabled() {
        return properties.isEnabled();
    }
}
