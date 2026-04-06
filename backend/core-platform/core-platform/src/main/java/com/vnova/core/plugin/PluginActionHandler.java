package com.vnova.core.plugin;

import com.vnova.contracts.plugin.PluginAction;
import com.vnova.contracts.plugin.PluginCommand;
import com.vnova.contracts.plugin.PluginResponse;

/**
 * Contract interface for Fake Commerce plugin action handlers.
 *
 * <p>Each implementation handles exactly one {@link PluginAction}
 * and returns a fully formatted {@link PluginResponse} built via
 * {@link PluginResponseBuilder}.</p>
 */
public interface PluginActionHandler {

    /**
     * Returns the single action this handler supports.
     *
     * @return the supported plugin action
     */
    PluginAction supportedAction();

    /**
     * Executes the action using the given command payload and returns
     * a structured response.
     *
     * @param command the inbound action-specific command
     * @return a structured success or failure plugin response
     */
    PluginResponse execute(PluginCommand command);
}
