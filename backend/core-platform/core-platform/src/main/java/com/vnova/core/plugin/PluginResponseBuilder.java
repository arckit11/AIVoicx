package com.vnova.core.plugin;

/**
 * Backward-compatible wrapper around the shared plugin response builder.
 *
 * <p>This class is intentionally not a Spring bean because the execution-layer
 * {@code PluginResponseBuilder} is already discovered via component scanning.</p>
 */
public class PluginResponseBuilder extends com.vnova.execution.plugin.PluginResponseBuilder {
}
