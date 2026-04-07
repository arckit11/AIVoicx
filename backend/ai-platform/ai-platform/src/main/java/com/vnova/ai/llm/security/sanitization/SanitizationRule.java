package com.vnova.ai.llm.security.sanitization;

import java.util.regex.Pattern;

public record SanitizationRule(
        String id,
        Pattern pattern,
        SanitizationAction defaultAction,
        String replacementToken
) {
}
