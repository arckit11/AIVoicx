package com.vnova.ai.llm.security.sanitization;

import java.util.Set;

public interface PromptSanitizationPolicy {
    SanitizationAction actionFor(SanitizationRule rule);

    Set<String> sensitiveFieldNames();

    boolean strictMode();

    boolean enabled();
}
