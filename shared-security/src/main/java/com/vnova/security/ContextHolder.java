package com.vnova.security;

/**
 * Thread-local holder for tenant and session context.
 * Used to propagate context through the request lifecycle.
 */
public final class ContextHolder {

    private static final ThreadLocal<TenantContext> TENANT = new ThreadLocal<>();
    private static final ThreadLocal<SessionContext> SESSION = new ThreadLocal<>();

    private ContextHolder() {
        // Utility class — no instantiation
    }

    // ── Tenant ──

    public static void setTenantContext(TenantContext ctx) {
        TENANT.set(ctx);
    }

    public static TenantContext getTenantContext() {
        return TENANT.get();
    }

    // ── Session ──

    public static void setSessionContext(SessionContext ctx) {
        SESSION.set(ctx);
    }

    public static SessionContext getSessionContext() {
        return SESSION.get();
    }

    // ── Cleanup ──

    public static void clear() {
        TENANT.remove();
        SESSION.remove();
    }
}
