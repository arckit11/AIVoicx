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
        return AgentIdResolver.resolve(this);
    }

    /**
     * Discoverable metadata for platform-level agent catalogs.
     */
    default AgentDescriptor descriptor() {
        return AgentMetadataResolver.resolve(this);
    }

    /**
     * Declared implementation version for this platform agent.
     */
    default String agentVersion() {
        return descriptor().version();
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
