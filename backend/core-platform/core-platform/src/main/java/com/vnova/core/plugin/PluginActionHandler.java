package com.vnova.core.plugin;

import com.vnova.contracts.plugin.PluginAction;
import com.vnova.contracts.plugin.PluginCommand;
import com.vnova.contracts.plugin.PluginResponse;
import com.vnova.core.agent.PlatformAgent;

/**
 * Contract interface for Fake Commerce plugin action handlers.
 *
 * <p>Each implementation handles exactly one {@link PluginAction}
 * and returns a fully formatted {@link PluginResponse} built via
 * {@link PluginResponseBuilder}.</p>
 */
public interface PluginActionHandler extends PlatformAgent<PluginCommand, PluginResponse> {

    @Override
    default String agentId() {
        String simpleName = getClass().getSimpleName();
        return (simpleName == null || simpleName.isBlank())
                ? getClass().getName()
                : simpleName;
    }

    /**
     * Returns the single action this handler supports.
     *
     * @return the supported plugin action
     */
    PluginAction supportedAction();

    @Override
    default boolean supports(PluginCommand command) {
        return command != null && command.action() == supportedAction();
    }

    /**
     * Executes the action using the given command payload and returns
     * a structured response.
     *
     * @param command the inbound action-specific command
     * @return a structured success or failure plugin response
     */
    @Override
    PluginResponse execute(PluginCommand command);
}
