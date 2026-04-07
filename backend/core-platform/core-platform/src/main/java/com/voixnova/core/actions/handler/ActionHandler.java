package com.voixnova.core.actions.handler;

import com.vnova.core.agent.PlatformAgent;
import com.voixnova.core.actions.ActionType;
import com.voixnova.core.actions.dto.ActionRequest;

/**
 * Interface for components that handle specific types of actions.
 */
public interface ActionHandler extends PlatformAgent<ActionRequest, Object> {

    @Override
    default String agentId() {
        String simpleName = getClass().getSimpleName();
        return (simpleName == null || simpleName.isBlank())
                ? getClass().getName()
                : simpleName;
    }

    /**
     * Determines if this handler supports the given ActionType.
     *
     * @param actionType The action type to check
     * @return true if supported, false otherwise
     */
    boolean supports(ActionType actionType);

    @Override
    default boolean supports(ActionRequest request) {
        if (request == null || request.getAction() == null) {
            return false;
        }
        return supports(ActionType.valueOf(request.getAction()));
    }

    /**
     * Handles the action request. It is assumed the request has already been validated.
     *
     * @param request The action request
     * @return The result of the action execution, or null if void
     */
    Object handle(ActionRequest request);

    @Override
    default Object execute(ActionRequest request) {
        return handle(request);
    }
}
