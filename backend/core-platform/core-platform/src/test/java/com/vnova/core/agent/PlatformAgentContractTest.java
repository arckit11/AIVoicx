package com.vnova.core.agent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.vnova.contracts.plugin.PluginAction;
import com.vnova.contracts.plugin.PluginCommand;
import com.vnova.contracts.plugin.PluginResponse;
import com.voixnova.core.actions.ActionType;
import com.voixnova.core.actions.dto.ActionRequest;
import com.voixnova.core.actions.handler.ActionHandler;
import com.vnova.core.plugin.PluginActionHandler;

class PlatformAgentContractTest {

    @AgentIdentifier("test.action-handler")
    @AgentMetadata(
            name = "Annotated Action Handler",
            version = "1.0.0",
            description = "Supports a single action handler contract for testing.",
            goal = "Verify action handlers expose the shared platform agent contract."
    )
    private static final class AnnotatedActionHandler implements ActionHandler {
        @Override
        public boolean supports(ActionType actionType) {
            return actionType == ActionType.ORDER_STATUS;
        }

        @Override
        public Object handle(ActionRequest request) {
            return request.getAction();
        }
    }

    @AgentIdentifier("test.plugin-handler")
    @AgentMetadata(
            name = "Annotated Plugin Handler",
            version = "1.0.0",
            description = "Supports a single plugin handler contract for testing.",
            goal = "Verify plugin handlers expose the shared platform agent contract."
    )
    private static final class AnnotatedPluginHandler implements PluginActionHandler {
        @Override
        public PluginAction supportedAction() {
            return PluginAction.CATALOG_SEARCH;
        }

        @Override
        public PluginResponse execute(PluginCommand command) {
            return PluginResponse.success(command, Map.of("query", command.payload().get("query")));
        }
    }

    @Test
    void actionHandlerSupportsRequestsThroughStandardAgentContract() {
        ActionHandler handler = new AnnotatedActionHandler();

        ActionRequest supportedRequest = new ActionRequest();
        supportedRequest.setAction(ActionType.ORDER_STATUS.name());
        supportedRequest.setPayload(Map.of("orderId", "123"));

        ActionRequest unsupportedRequest = new ActionRequest();
        unsupportedRequest.setAction(ActionType.ADMIN_CLEAR_ORDER_OVERRIDE.name());
        unsupportedRequest.setPayload(Map.of());

        assertNotNull(handler.agentId());
        assertFalse(handler.agentId().isBlank());
        assertEquals("test.action-handler", handler.agentId());
        assertEquals("Annotated Action Handler", handler.descriptor().name());
        assertEquals("1.0.0", handler.agentVersion());
        assertTrue(handler.supports(supportedRequest));
        assertFalse(handler.supports(unsupportedRequest));
        assertEquals(ActionType.ORDER_STATUS.name(), handler.execute(supportedRequest));
    }

    @Test
    void pluginHandlerSupportsCommandsThroughStandardAgentContract() {
        PluginActionHandler handler = new AnnotatedPluginHandler();

        PluginCommand supportedCommand = new PluginCommand(
                PluginAction.CATALOG_SEARCH,
                Map.of("query", "shoes"),
                "session-1",
                "tenant-1",
                "cid-1",
                Instant.now());

        PluginCommand unsupportedCommand = new PluginCommand(
                PluginAction.CART_VIEW,
                Map.of(),
                "session-1",
                "tenant-1",
                "cid-2",
                Instant.now());

        assertNotNull(handler.agentId());
        assertFalse(handler.agentId().isBlank());
        assertEquals("test.plugin-handler", handler.agentId());
        assertEquals("Annotated Plugin Handler", handler.descriptor().name());
        assertEquals("1.0.0", handler.agentVersion());
        assertTrue(handler.supports(supportedCommand));
        assertFalse(handler.supports(unsupportedCommand));
        assertEquals("shoes", handler.execute(supportedCommand).data().get("query"));
    }
}
