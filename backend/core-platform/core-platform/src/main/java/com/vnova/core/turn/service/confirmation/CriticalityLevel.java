package com.vnova.core.turn.service.confirmation;

/**
 * Enum representing the criticality level of an action.
 * Used to determine whether explicit voice confirmation is required.
 */
public enum CriticalityLevel {
    /**
     * Critical action that could result in data loss or destructive changes.
     * Examples: Delete account, delete order, clear all data
     * MUST have explicit voice confirmation
     */
    CRITICAL(true, true, 30000),  // 30 second timeout

    /**
     * Important action that affects user state significantly.
     * Examples: Complete payment, checkout, change password
     * Should have voice confirmation
     */
    IMPORTANT(true, false, 15000),  // 15 second timeout

    /**
     * Normal action that modifies some state but is reversible.
     * Examples: Add/remove item, update quantity
     * May skip confirmation based on user preference
     */
    NORMAL(false, false, 5000),  // 5 second timeout

    /**
     * Low-impact action, mostly read-only.
     * Examples: View cart, search products, get info
     * No confirmation needed
     */
    LOW(false, false, 0);  // No timeout

    private final boolean requiresConfirmation;
    private final boolean forceConfirmation;
    private final long confirmationTimeoutMs;

    CriticalityLevel(boolean requiresConfirmation, boolean forceConfirmation, long confirmationTimeoutMs) {
        this.requiresConfirmation = requiresConfirmation;
        this.forceConfirmation = forceConfirmation;
        this.confirmationTimeoutMs = confirmationTimeoutMs;
    }

    /**
     * Whether this action requires confirmation.
     * Even if false, user preferences may trigger confirmation.
     */
    public boolean isConfirmationRequired() {
        return requiresConfirmation;
    }

    /**
     * Whether confirmation is mandatory regardless of user preference.
     */
    public boolean isConfirmationForced() {
        return forceConfirmation;
    }

    /**
     * Maximum time to wait for user confirmation.
     */
    public long getConfirmationTimeoutMs() {
        return confirmationTimeoutMs;
    }
}
