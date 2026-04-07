package com.vnova.core.bootstrap;

import java.util.concurrent.atomic.AtomicReference;

/**
 * Thread-safe holder for the unique boot identifier of the current execution.
 */
public final class BootContext {

    private static final AtomicReference<String> BOOT_ID = new AtomicReference<>(BootIdGenerator.generateId());

    private BootContext() {
        // Utility class
    }

    /**
     * @return The unique boot ID for the current application run.
     */
    public static String getBootId() {
        return BOOT_ID.get();
    }
}
