package com.vnova.core.agent;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Registers all platform-managed agents by stable identifier and rejects duplicates at startup.
 */
@Component
public class AgentRegistry {

    private static final Logger log = LoggerFactory.getLogger(AgentRegistry.class);

    private final Map<String, RegisteredAgent> agentsById;

    public AgentRegistry(Collection<PlatformAgent<?, ?>> agents) {
        Map<String, RegisteredAgent> registeredAgents = new LinkedHashMap<>();

        for (PlatformAgent<?, ?> agent : agents) {
            AgentDescriptor descriptor = agent.descriptor();
            String agentId = normalizeAgentId(descriptor.agentId());
            RegisteredAgent existing = registeredAgents.put(agentId, new RegisteredAgent(agent, descriptor));

            if (existing != null) {
                throw new IllegalStateException(
                        "Duplicate agent identifier registered: '" + agentId + "' by "
                                + existing.agent().getClass().getName() + " and " + agent.getClass().getName());
            }

            log.info("Registered platform agent '{}' ({}) as {}", agentId, descriptor.name(), agent.getClass().getName());
        }

        this.agentsById = Collections.unmodifiableMap(registeredAgents);
        log.info("AgentRegistry initialized with {} agent(s): {}", agentsById.size(), agentsById.keySet());
    }

    public boolean isRegistered(String agentId) {
        return agentId != null && agentsById.containsKey(agentId);
    }

    public PlatformAgent<?, ?> getRequiredAgent(String agentId) {
        if (agentId == null || agentId.isBlank()) {
            throw new IllegalArgumentException("Agent identifier must not be blank");
        }

        RegisteredAgent registration = agentsById.get(agentId);
        if (registration == null) {
            throw new IllegalArgumentException(
                    "No platform agent registered with identifier '" + agentId + "'. Available: " + agentsById.keySet());
        }

        return registration.agent();
    }

    public Set<String> getRegisteredAgentIds() {
        return agentsById.keySet();
    }

    public List<AgentDescriptor> getRegisteredAgents() {
        return agentsById.values().stream()
                .map(RegisteredAgent::descriptor)
                .toList();
    }

    public AgentDescriptor getRequiredDescriptor(String agentId) {
        if (agentId == null || agentId.isBlank()) {
            throw new IllegalArgumentException("Agent identifier must not be blank");
        }

        RegisteredAgent registration = agentsById.get(agentId);
        if (registration == null) {
            throw new IllegalArgumentException(
                    "No platform agent registered with identifier '" + agentId + "'. Available: " + agentsById.keySet());
        }

        return registration.descriptor();
    }

    private String normalizeAgentId(String agentId) {
        if (agentId == null || agentId.isBlank()) {
            throw new IllegalStateException("Platform agent registered with a blank identifier");
        }
        return agentId.trim();
    }

    private record RegisteredAgent(PlatformAgent<?, ?> agent, AgentDescriptor descriptor) {
    }
}
