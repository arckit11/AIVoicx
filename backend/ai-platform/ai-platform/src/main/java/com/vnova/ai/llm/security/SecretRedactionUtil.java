package com.vnova.ai.llm.security;

import java.util.regex.Pattern;

public final class SecretRedactionUtil {

    private static final Pattern BEARER_PATTERN = Pattern.compile("(?i)Bearer\\s+[A-Za-z0-9._\\-+/=]+");
    private static final Pattern API_KEY_PATTERN = Pattern.compile("(?i)(api[_-]?key\\s*[:=]\\s*)[A-Za-z0-9_\\-]{6,}");
    private static final Pattern AUTH_HEADER_PATTERN = Pattern.compile("(?i)(authorization\\s*[:=]\\s*)([^,;\\s]+)");
    private static final Pattern PASSWORD_PATTERN = Pattern.compile("(?i)(password|secret)\\s*[:=]\\s*[^,;\\s]+");

    private SecretRedactionUtil() {
    }

    public static String redactSecret(String secret) {
        if (secret == null || secret.isBlank()) {
            return "[REDACTED]";
        }
        if (secret.length() <= 4) {
            return "****";
        }
        return secret.substring(0, 2) + "****" + secret.substring(secret.length() - 2);
    }

    public static String redactErrorMessage(String message) {
        if (message == null || message.isBlank()) {
            return "";
        }
        String sanitized = BEARER_PATTERN.matcher(message).replaceAll("Bearer [REDACTED]");
        sanitized = API_KEY_PATTERN.matcher(sanitized).replaceAll("$1[REDACTED]");
        sanitized = AUTH_HEADER_PATTERN.matcher(sanitized).replaceAll("$1[REDACTED]");
        return PASSWORD_PATTERN.matcher(sanitized).replaceAll("$1=[REDACTED]");
    }
}
