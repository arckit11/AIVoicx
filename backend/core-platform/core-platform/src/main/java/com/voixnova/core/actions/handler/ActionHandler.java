package com.voixnova.core.actions.handler;

import com.voixnova.core.actions.ActionType;
import com.voixnova.core.actions.dto.ActionRequest;

/**
 * Interface for components that handle specific types of actions.
 */
public interface ActionHandler {

    /**
     * Determines if this handler supports the given ActionType.
     *
     * @param actionType The action type to check
     * @return true if supported, false otherwise
     */
    boolean supports(ActionType actionType);

    /**
     * Handles the action request. It is assumed the request has already been validated.
     *
     * @param request The action request
     * @return The result of the action execution, or null if void
     */
    Object handle(ActionRequest request);
}
