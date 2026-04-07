package com.vnova.contracts.plugin;

/**
 * Status of a plugin response.
 *
 * <p>Pure Java — no Spring, no provider-specific annotations.</p>
 */
public enum PluginResponseStatus {

    /** The command was executed successfully. */
    SUCCESS,

    /** The command failed (validation error, unknown action, handler error, etc.). */
    FAILURE
}
