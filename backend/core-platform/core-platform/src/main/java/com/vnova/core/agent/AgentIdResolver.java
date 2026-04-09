package com.vnova.core.agent;

import org.springframework.aop.support.AopUtils;
import org.springframework.core.annotation.AnnotationUtils;

/**
 * Resolves stable agent identifiers while remaining proxy-safe for Spring beans.
 */
public final class AgentIdResolver {

    private AgentIdResolver() {
    }

    public static String resolve(Object candidate) {
        if (candidate == null) {
            throw new IllegalArgumentException("Agent candidate must not be null");
        }

        Class<?> targetClass = AopUtils.getTargetClass(candidate);
        if (targetClass == null) {
            targetClass = candidate.getClass();
        }

        AgentIdentifier identifier = AnnotationUtils.findAnnotation(targetClass, AgentIdentifier.class);
        if (identifier != null && identifier.value() != null && !identifier.value().isBlank()) {
            return identifier.value().trim();
        }

        String simpleName = targetClass.getSimpleName();
        return (simpleName == null || simpleName.isBlank())
                ? targetClass.getName()
                : simpleName;
    }
}
