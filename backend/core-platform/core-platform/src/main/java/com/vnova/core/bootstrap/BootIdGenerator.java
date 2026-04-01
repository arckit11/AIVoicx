package com.vnova.core.bootstrap;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import com.vnova.ai.utils.DeterministicUUID;

/**
 * Utility to generate a unique identifier for the current boot session
 * with a human-readable time prefix.
 * 
 * Format: boot-YYYYMMDD-HHMMSS-UUID
 */
public final class BootIdGenerator {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private BootIdGenerator() {
        // Utility class
    }

    /**
     * Generates a new unique boot ID.
     * 
     * @return The formatted boot ID string.
     */
    public static String generateId() {

    LocalDateTime now = LocalDateTime.now();
    String timestamp = now.format(FORMATTER);

    long seed = now.toString().hashCode();
    String uuidSnippet = DeterministicUUID.fromSeed(seed).toString().substring(0, 8);

    return String.format("boot-%s-%s", timestamp, uuidSnippet);
}
}
