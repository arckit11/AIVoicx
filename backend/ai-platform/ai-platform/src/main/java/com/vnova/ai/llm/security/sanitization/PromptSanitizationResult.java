package com.vnova.ai.llm.security.sanitization;

import java.util.Collections;
import java.util.Set;
import java.util.TreeSet;

public record PromptSanitizationResult(
        int originalLength,
        String sanitizedPrompt,
        Set<String> triggeredRules,
        SanitizationAction actionTaken,
        boolean blocked
) {
    public PromptSanitizationResult {
        triggeredRules = triggeredRules == null
                ? Set.of()
                : Collections.unmodifiableSet(new TreeSet<>(triggeredRules));
        sanitizedPrompt = sanitizedPrompt == null ? "" : sanitizedPrompt;
        actionTaken = actionTaken == null ? SanitizationAction.ALLOW : actionTaken;
    }

    public boolean hasFindings() {
        return !triggeredRules.isEmpty();
    }
}
