package com.vnova.core.commerce.action;

import com.vnova.core.agent.AgentIdentifier;
import com.vnova.core.agent.AgentMetadata;
import com.vnova.execution.commerce.plugin.OrderPlugin;
import com.vnova.execution.commerce.plugin.OrderPluginManager;
import com.voixnova.core.actions.ActionType;
import com.voixnova.core.actions.dto.ActionRequest;
import com.voixnova.core.actions.handler.ActionHandler;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Handles the ADMIN_CLEAR_ORDER_OVERRIDE action to restore deterministic behavior.
 * 
 * ✓ DECOUPLED: Uses OrderPlugin interface, not specific implementation
 * ✓ CONFIGURABLE: Plugin is selected via OrderPluginManager
 * ✓ TESTABLE: Can be tested with any OrderPlugin implementation
 */
@Component
@AgentIdentifier("commerce.admin-clear-order-override-action")
@AgentMetadata(
        name = "Admin Clear Override Action Agent",
        version = "1.0.0",
        description = "Clears previously applied order status overrides and restores normal order state behavior.",
        goal = "Remove manual order overrides and return an order to its standard state flow."
)
public class AdminClearOrderOverrideActionHandler implements ActionHandler {

    private final OrderPluginManager orderPluginManager;

    public AdminClearOrderOverrideActionHandler(OrderPluginManager orderPluginManager) {
        this.orderPluginManager = orderPluginManager;
    }

    @Override
    public boolean supports(ActionType actionType) {
        return ActionType.ADMIN_CLEAR_ORDER_OVERRIDE == actionType;
    }

    @Override
    public Object handle(ActionRequest request) {
        String orderId = (String) request.getPayload().get("order_id");
        OrderPlugin plugin = orderPluginManager.getDefaultPlugin();
        plugin.clearOverride(orderId);

        return Map.of(
            "order_id", orderId,
            "message", "Order override cleared. Restored to deterministic state."
        );
    }
}

