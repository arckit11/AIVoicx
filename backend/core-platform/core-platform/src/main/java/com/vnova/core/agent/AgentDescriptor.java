package com.vnova.core.agent;

/**
 * Immutable discovery view of a registered platform agent.
 *
 * @param agentId stable identifier used for routing and diagnostics
 * @param name user-facing agent name
 * @param version semantic or release version for this agent implementation
 * @param description short summary of what the agent does
 * @param goal desired outcome the agent is responsible for
 */
public record AgentDescriptor(
        String agentId,
        String name,
        String version,
        String description,
        String goal
) {
}
