package com.vnova.core.context;

import com.vnova.core.exception.MissingTenantContextException;

/**
 * Holder for storing and retrieving the {@link TenantContext} in a request-scoped
 * {@link ThreadLocal}.
 */
public final class TenantContextHolder {

    private static final ThreadLocal<TenantContext> CONTEXT = new ThreadLocal<>();

    private TenantContextHolder() {
    }

    /**
     * Set the current {@link TenantContext}.
     *
     * @param context the tenant context, must not be {@code null}
     */
    public static void set(TenantContext context) {
        if (context == null) {
            throw new IllegalArgumentException("TenantContext must not be null");
        }
        CONTEXT.set(context);
    }

    /**
     * Get the current {@link TenantContext}.
     *
     * @return the current tenant context
     * @throws MissingTenantContextException if no context is associated with the current thread
     */
    public static TenantContext get() {
        TenantContext context = CONTEXT.get();
        if (context == null) {
            throw new MissingTenantContextException("Tenant context is required for this operation.");
        }
        return context;
    }

    /**
     * Clear the current {@link TenantContext} from the underlying {@link ThreadLocal}.
     */
    public static void clear() {
        CONTEXT.remove();
    }

    /**
     * Backwards-compatible alias for {@link #set(TenantContext)}.
     */
    public static void setContext(TenantContext context) {
        set(context);
    }

    /**
     * Backwards-compatible alias for {@link #get()}.
     */
    public static TenantContext getContext() {
        return get();
    }

    /**
     * Convenience accessor for the current tenant id.
     *
     * @return the tenant id
     */
    public static String getTenantId() {
        return get().getTenantId();
    }

    /**
     * Convenience accessor for the current session id.
     *
     * @return the session id
     */
    public static String getSessionId() {
        return get().getSessionId();
    }
}
