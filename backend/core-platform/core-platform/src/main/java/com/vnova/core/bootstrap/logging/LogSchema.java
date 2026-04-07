package com.vnova.core.bootstrap.logging;

/**
 * Centralized constants for structured log field names used across the
 * platform.
 *
 * <p>
 * All MDC keys and structured log field names must reference constants from
 * this class to ensure consistency across modules and log aggregation tools.
 * </p>
 */
public final class LogSchema {

    private LogSchema() {
        // Utility class — no instantiation
    }

    // ── Boot Lifecycle ──────────────────────────────────────────────────────

    /** Unique UUID generated per application startup. */
    public static final String BOOT_INSTANCE_ID = "bootInstanceId";

    /** Prefix tag for all boot lifecycle log lines. */
    public static final String BOOT_TAG = "[BOOT]";

    // ── Service Identity ────────────────────────────────────────────────────

    /** Service name (e.g. "core-platform"). */
    public static final String SERVICE_NAME = "service.name";

    /** Service version (e.g. "1.0.0-SNAPSHOT"). */
    public static final String SERVICE_VERSION = "service.version";

    /** Runtime environment (e.g. "LOCAL", "DEV", "STAGING", "PROD"). */
    public static final String ENVIRONMENT = "environment";

    // ── Request Context ─────────────────────────────────────────────────────

    /** Tenant identifier for multi-tenant isolation. */
    public static final String TENANT_ID = "tenantId";

    /** Session identifier for conversational context tracking. */
    public static final String SESSION_ID = "sessionId";
}
