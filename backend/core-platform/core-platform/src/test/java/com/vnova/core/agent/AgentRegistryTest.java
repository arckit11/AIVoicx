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
    }

    @Test
    void rejectsDuplicateAgentIdentifiers() {
        IllegalStateException error = assertThrows(
                IllegalStateException.class,
                () -> new AgentRegistry(List.of(new DuplicateAgentOne(), new DuplicateAgentTwo())));

        assertTrue(error.getMessage().contains("Duplicate agent identifier registered"));
        assertTrue(error.getMessage().contains("test.duplicate-agent"));
    }

    @AgentIdentifier("test.first-agent")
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
}
