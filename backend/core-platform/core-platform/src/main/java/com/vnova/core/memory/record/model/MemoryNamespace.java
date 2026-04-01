package com.vnova.core.memory.record.model;

import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Canonical namespace descriptor for memory isolation.
 *
 * <p>
 * Format: {@code service:agent:session[:user]}.
 * </p>
 */
public record MemoryNamespace(String service, String agent, String session, String user) {

    private static final Pattern SEGMENT_PATTERN = Pattern.compile("^[A-Za-z0-9._-]{1,100}$");

    public MemoryNamespace {
        validateSegment("service", service);
        validateSegment("agent", agent);
        validateSegment("session", session);
        if (user != null && !user.isBlank()) {
            validateSegment("user", user);
        }
        user = normalizeNullable(user);
    }

    public String canonical() {
        if (user == null) {
            return String.join(":", service, agent, session);
        }
        return String.join(":", service, agent, session, user);
    }

    public Optional<String> userOptional() {
        return Optional.ofNullable(user);
    }

    public static MemoryNamespace parse(String namespace) {
        Objects.requireNonNull(namespace, "namespace must not be null");
        String[] parts = namespace.split(":");
        if (parts.length < 3 || parts.length > 4) {
            throw new IllegalArgumentException("namespace must have 3 or 4 segments: service:agent:session[:user]");
        }
        return new MemoryNamespace(parts[0], parts[1], parts[2], parts.length == 4 ? parts[3] : null);
    }

    private static void validateSegment(String name, String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " segment must not be blank");
        }
        if (!SEGMENT_PATTERN.matcher(value).matches()) {
            throw new IllegalArgumentException(name + " segment contains invalid characters");
        }
    }

    private static String normalizeNullable(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value;
    }
}
