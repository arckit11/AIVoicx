package com.vnova.core.context;

/**
 * Static holder for {@link TenantContext} using ThreadLocal.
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

    public static void clear() {
        CONTEXT.remove();
    }

    public static String getTenantId() {
        TenantContext context = get();
        return context != null ? context.getTenantId() : null;
    }

    public static String getSessionId() {
        TenantContext context = get();
        return context != null ? context.getSessionId() : null;
    }
}
