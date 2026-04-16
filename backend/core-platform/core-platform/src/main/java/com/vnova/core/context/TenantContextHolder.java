package com.vnova.core.context;

/**
 * Thread-local holder for tenant and session context.
 */
public final class TenantContextHolder {

    private static final ThreadLocal<TenantContext> CONTEXT = new ThreadLocal<>();

    private TenantContextHolder() {
    }

    public static void set(TenantContext context) {
        CONTEXT.set(context);
    }

    public static TenantContext get() {
        return CONTEXT.get();
    }

    public static String getTenantId() {
        TenantContext context = CONTEXT.get();
        return context == null ? null : context.getTenantId();
    }

    public static String getSessionId() {
        TenantContext context = CONTEXT.get();
        return context == null ? null : context.getSessionId();
    }

    public static void clear() {
        CONTEXT.remove();
    }
}
