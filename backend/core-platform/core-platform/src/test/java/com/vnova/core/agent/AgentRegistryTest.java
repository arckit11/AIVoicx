package com.vnova.core.agent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

class AgentRegistryTest {

    @Test
    void registersAgentsUsingStableAnnotatedIdentifiers() {
        PlatformAgent<String, String> first = new FirstTestAgent();
        PlatformAgent<String, String> second = new SecondTestAgent();

        AgentRegistry registry = new AgentRegistry(List.of(first, second));

        assertTrue(registry.isRegistered("test.first-agent"));
        assertTrue(registry.isRegistered("test.second-agent"));
        assertEquals(Set.of("test.first-agent", "test.second-agent"), registry.getRegisteredAgentIds());
        assertEquals(
                List.of(
                        new AgentDescriptor(
                                "test.first-agent",
                                "First Test Agent",
                                "1.0.0",
                                "Handles the first test workflow.",
                                "Prove registry metadata is centrally available."),
                        new AgentDescriptor(
                                "test.second-agent",
                                "Second Test Agent",
                                "2.1.0",
                                "Handles the second test workflow.",
                                "Prove the registry preserves multiple agent descriptors.")),
                registry.getRegisteredAgents());
    }

    @Test
    void rejectsDuplicateAgentIdentifiers() {
        IllegalStateException error = assertThrows(
                IllegalStateException.class,
                () -> new AgentRegistry(List.of(new DuplicateAgentOne(), new DuplicateAgentTwo())));

        assertTrue(error.getMessage().contains("Duplicate agent identifier registered"));
        assertTrue(error.getMessage().contains("test.duplicate-agent"));
    }

    @Test
    void rejectsAgentsMissingMetadata() {
        IllegalStateException error = assertThrows(
                IllegalStateException.class,
                () -> new AgentRegistry(List.of(new MissingMetadataAgent())));

        assertTrue(error.getMessage().contains("missing required @AgentMetadata"));
    }

    @AgentIdentifier("test.first-agent")
    @AgentMetadata(
            name = "First Test Agent",
            version = "1.0.0",
            description = "Handles the first test workflow.",
            goal = "Prove registry metadata is centrally available."
    )
    private static final class FirstTestAgent implements PlatformAgent<String, String> {

        @Override
        public boolean supports(String command) {
            return true;
        }

        @Override
        public String execute(String command) {
            return command;
        }
    }

    @AgentIdentifier("test.second-agent")
    @AgentMetadata(
            name = "Second Test Agent",
            version = "2.1.0",
            description = "Handles the second test workflow.",
            goal = "Prove the registry preserves multiple agent descriptors."
    )
    private static final class SecondTestAgent implements PlatformAgent<String, String> {

        @Override
        public boolean supports(String command) {
            return true;
        }

        @Override
        public String execute(String command) {
            return command;
        }
    }

    @AgentIdentifier("test.duplicate-agent")
    @AgentMetadata(
            name = "Duplicate Agent One",
            version = "1.0.0",
            description = "First duplicate test agent.",
            goal = "Trigger duplicate registration validation."
    )
    private static final class DuplicateAgentOne implements PlatformAgent<String, String> {

        @Override
        public boolean supports(String command) {
            return true;
        }

        @Override
        public String execute(String command) {
            return command;
        }
    }

    @AgentIdentifier("test.duplicate-agent")
    @AgentMetadata(
            name = "Duplicate Agent Two",
            version = "1.1.0",
            description = "Second duplicate test agent.",
            goal = "Trigger duplicate registration validation."
    )
    private static final class DuplicateAgentTwo implements PlatformAgent<String, String> {

        @Override
        public boolean supports(String command) {
            return true;
        }

        @Override
        public String execute(String command) {
            return command;
        }
    }

    @AgentIdentifier("test.missing-metadata")
    private static final class MissingMetadataAgent implements PlatformAgent<String, String> {

        @Override
        public boolean supports(String command) {
            return true;
        }

        @Override
        public String execute(String command) {
            return command;
        }
    }
}
