package com.vnova.core.bootstrap;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

public final class BootIdGenerator {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private BootIdGenerator() {
    }

    public static String generateId() {
        LocalDateTime now = LocalDateTime.now();
        String timestamp = now.format(FORMATTER);
        String uuidSnippet = UUID.randomUUID().toString().substring(0, 8);
        return String.format("boot-%s-%s", timestamp, uuidSnippet);
    }
}
