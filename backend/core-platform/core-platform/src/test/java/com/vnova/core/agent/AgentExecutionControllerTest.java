package com.vnova.core.agent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.vnova.core.agent.controller.AgentExecutionController;
import com.vnova.core.agent.service.AgentExecutionService;
import com.vnova.core.api.dto.ApiResponse;

class AgentExecutionControllerTest {

    @Test
    void listsRegisteredAgentsForDiscovery() {
        AgentExecutionService executionService = mock(AgentExecutionService.class);
        AgentRegistry registry = new AgentRegistry(List.of(new DiscoverableTestAgent()));
        AgentExecutionController controller = new AgentExecutionController(executionService, registry);

        ApiResponse<List<AgentDescriptor>> response = controller.listAgents().block().getBody();

        assertEquals(1, response.getData().size());
        assertEquals("test.discovery-agent", response.getData().get(0).agentId());
        assertEquals("Discovery Test Agent", response.getData().get(0).name());
        assertEquals("1.0.0", response.getData().get(0).version());
    }

    @AgentIdentifier("test.discovery-agent")
    @AgentMetadata(
            name = "Discovery Test Agent",
            version = "1.0.0",
            description = "Exposes metadata through the discovery endpoint.",
            goal = "Verify agents are discoverable through the controller."
    )
    private static final class DiscoverableTestAgent implements PlatformAgent<String, String> {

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
