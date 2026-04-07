package com.vnova.core.bootstrap.logging;

import org.slf4j.MDC;

/**
 * Utility for managing MDC (Mapped Diagnostic Context) fields consistently.
 *
 * <p>
 * Boot-level context is set once at application startup and persists for the
 * lifetime of the JVM. Request-level context is set per incoming request
 * and cleared after the request completes.
 * </p>
 *
 * <p>
 * All field names reference {@link LogSchema} constants to guarantee
 * consistency with the structured log schema.
 * </p>
 */
public final class LogContext {

    private LogContext() {
        // Utility class — no instantiation
    }

    // ── Boot-Level Context ──────────────────────────────────────────────────

    /**
     * Sets boot-level MDC fields that persist for the entire application lifecycle.
     * Should be called once during {@code CoreStartupOrchestrator.run()}.
     *
     * @param bootInstanceId unique UUID for this startup
     * @param serviceName    the service name (e.g. "core-platform")
     * @param version        the service version (e.g. "1.0.0-SNAPSHOT")
     * @param environment    the runtime environment (e.g. "LOCAL")
     */
    public static void setBootContext(String bootInstanceId,
            String serviceName,
            String version,
            String environment) {
        MDC.put(LogSchema.BOOT_INSTANCE_ID, bootInstanceId);
        MDC.put(LogSchema.SERVICE_NAME, serviceName);
        MDC.put(LogSchema.SERVICE_VERSION, version);
        MDC.put(LogSchema.ENVIRONMENT, environment);
    }

    /**
     * Clears all boot-level MDC fields.
     */
    public static void clearBootContext() {
        MDC.remove(LogSchema.BOOT_INSTANCE_ID);
        MDC.remove(LogSchema.SERVICE_NAME);
        MDC.remove(LogSchema.SERVICE_VERSION);
        MDC.remove(LogSchema.ENVIRONMENT);
    }

    // ── Request-Level Context ───────────────────────────────────────────────

    /**
     * Sets per-request MDC fields for multi-tenant and session tracking.
     *
     * @param tenantId  the tenant identifier
     * @param sessionId the session identifier
     */
    public static void setRequestContext(String tenantId, String sessionId) {
        MDC.put(LogSchema.TENANT_ID, tenantId);
        MDC.put(LogSchema.SESSION_ID, sessionId);
    }

    /**
     * Clears per-request MDC fields. Should be called at the end of each request.
     */
    public static void clearRequestContext() {
        MDC.remove(LogSchema.TENANT_ID);
        MDC.remove(LogSchema.SESSION_ID);
    }
}
