package com.vnova.observability.logging;

/**
 * Constants for structured logging — MDC keys and log markers.
 */
public final class LogConstants {

    private LogConstants() {
        // Utility class
    }

    // ── MDC Keys ──
    public static final String TENANT_ID   = "tenantId";
    public static final String SESSION_ID  = "sessionId";
    public static final String ACTION_TYPE = "actionType";
    public static final String REQUEST_ID  = "requestId";

    // ── Log Markers ──
    public static final String MARKER_CONVERSATION = "CONVERSATION";
    public static final String MARKER_EXECUTION    = "EXECUTION";
    public static final String MARKER_AI           = "AI";
    public static final String MARKER_MEMORY       = "MEMORY";
}
