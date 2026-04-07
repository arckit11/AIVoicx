package com.vnova.ai.llm.security.sanitization;

public enum SanitizationAction {
    ALLOW(0),
    MASK(1),
    REDACT(2),
    BLOCK(3);

    private final int priority;

    SanitizationAction(int priority) {
        this.priority = priority;
    }

    public boolean strongerThan(SanitizationAction other) {
        return this.priority > other.priority;
    }
}
