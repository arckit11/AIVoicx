<<<<<<< HEAD
package com.vnova.core.context;

/**
 * Static holder for {@link TenantContext} using ThreadLocal.
 * 
 * <p>
 * This provides access to the current tenant ID and session ID across the call stack
 * in synchronous (Servlet) and some mixed Reactor contexts.
 * </p>
 */
public final class TenantContextHolder {

    private static final ThreadLocal<TenantContext> CONTEXT = new ThreadLocal<>();

    private TenantContextHolder() {
        // Prevent instantiation
    }

    /**
     * Stores a {@link TenantContext} in the current thread.
     */
    public static void set(TenantContext context) {
        CONTEXT.set(context);
    }

    /**
     * Returns the current {@link TenantContext} stored in the thread.
     */
    public static TenantContext get() {
        return CONTEXT.get();
    }

    /**
     * Clears the {@link TenantContext} from the thread.
     */
    public static void clear() {
        CONTEXT.remove();
    }

    /**
     * Convenience method to get only the tenant ID.
     */
    public static String getTenantId() {
        TenantContext context = get();
        return context != null ? context.getTenantId() : null;
    }

    /**
     * Convenience method to get only the session ID.
     */
    public static String getSessionId() {
        TenantContext context = get();
        return context != null ? context.getSessionId() : null;
    }
}
=======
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
>>>>>>> acf23970f9e98c197cb1c821674e7b09b2c43b4c
