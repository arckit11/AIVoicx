package com.vnova.core.agent;

/**
 * Resolves required discovery metadata from a platform agent implementation.
 */
public final class AgentMetadataResolver {

    private AgentMetadataResolver() {
    }

    public static AgentDescriptor resolve(Object agent) {
        if (agent == null) {
            throw new IllegalStateException("Cannot resolve metadata for a null platform agent");
        }

        Class<?> agentType = agent.getClass();
        AgentMetadata metadata = agentType.getAnnotation(AgentMetadata.class);
        if (metadata == null) {
            throw new IllegalStateException(
                    "Platform agent '" + agentType.getName() + "' is missing required @AgentMetadata");
        }

        String agentId = AgentIdResolver.resolve(agent);
        String name = requireText(metadata.name(), agentType, "name");
        String version = requireText(metadata.version(), agentType, "version");
        String description = requireText(metadata.description(), agentType, "description");
        String goal = requireText(metadata.goal(), agentType, "goal");

        return new AgentDescriptor(agentId, name, version, description, goal);
    }

    private static String requireText(String value, Class<?> agentType, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    "Platform agent '" + agentType.getName() + "' has blank @AgentMetadata " + fieldName);
        }
        return value.trim();
    }
}
