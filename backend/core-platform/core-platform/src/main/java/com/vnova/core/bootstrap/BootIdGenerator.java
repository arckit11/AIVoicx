package com.vnova.core.bootstrap;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
<<<<<<< HEAD

=======
>>>>>>> 536ad31bf62081e42ee0a5bfe7b8547434a5158d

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

<<<<<<< HEAD
    String uuidSnippet = UUID.randomUUID().toString().substring(0, 8);
=======
        long seed = now.toString().hashCode();
        UUID deterministic = UUID.nameUUIDFromBytes(Long.toString(seed).getBytes(StandardCharsets.UTF_8));
        String uuidSnippet = deterministic.toString().substring(0, 8);
>>>>>>> 536ad31bf62081e42ee0a5bfe7b8547434a5158d

        return String.format("boot-%s-%s", timestamp, uuidSnippet);
    }
}
