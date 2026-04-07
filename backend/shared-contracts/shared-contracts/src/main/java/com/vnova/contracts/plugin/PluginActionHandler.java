package com.vnova.contracts.plugin;

import com.vnova.contracts.plugin.PluginAction;
import com.vnova.contracts.plugin.PluginCommand;
import com.vnova.contracts.plugin.PluginResponse;

/**
 * Contract interface for plugin action handlers.
 */
public interface PluginActionHandler {

    PluginAction supportedAction();

    PluginResponse execute(PluginCommand command);
}
