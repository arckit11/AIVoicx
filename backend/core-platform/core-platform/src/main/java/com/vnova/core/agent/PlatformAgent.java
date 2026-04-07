package com.vnova.core.agent;

/**
 * Standard contract for platform-managed agents.
 *
 * @param <C> command/request type accepted by the agent
 * @param <R> result type returned by the agent
 */
public interface PlatformAgent<C, R> {

    /**
     * Stable identifier for logging, routing, and diagnostics.
     */
    default String agentId() {
        String simpleName = getClass().getSimpleName();
        return (simpleName == null || simpleName.isBlank())
                ? getClass().getName()
                : simpleName;
    }

    /**
     * Whether the agent can handle the supplied request.
     */
    boolean supports(C command);

    /**
     * Execute the request through the agent.
     */
    R execute(C command);
}
