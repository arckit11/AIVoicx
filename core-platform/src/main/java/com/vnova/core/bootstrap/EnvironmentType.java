package com.vnova.core.bootstrap;

/**
 * Allowed runtime environments for the vNova platform.
 *
 * <p>
 * Used by {@link com.vnova.core.bootstrap.properties.PlatformProperties}
 * to enforce type-safe environment binding. Spring Boot handles
 * case-insensitive conversion from YAML values (e.g. {@code "dev"}
 * binds to {@code DEV}).
 * </p>
 *
 * <p>
 * Any value not matching one of these constants will cause a binding
 * failure at application startup, preventing misconfiguration.
 * </p>
 */
public enum EnvironmentType {

    LOCAL,
    DEV,
    STAGING,
    PROD
}
