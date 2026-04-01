package com.vnova.core.resilience;

/**
 * Explicit recovery outcomes used by the platform after a failed operation.
 */
public enum RecoveryAction {
    RETRY_PRIMARY,
    RETURN_PARTIAL_RESPONSE,
    RETURN_SAFE_FALLBACK,
    FAIL_FAST
}
