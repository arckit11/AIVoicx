package com.vnova.core.commerce.action;

import com.vnova.core.agent.AgentIdentifier;
import com.vnova.core.agent.AgentMetadata;
import com.vnova.core.commerce.model.OrderStatus;
import com.vnova.core.commerce.model.OverrideResponseModel;
import com.vnova.execution.commerce.plugin.OrderPlugin;
import com.vnova.execution.commerce.plugin.OrderPluginManager;
import com.voixnova.core.actions.ActionType;
import com.voixnova.core.actions.dto.ActionRequest;
import com.voixnova.core.actions.exception.InvalidActionException;
import com.voixnova.core.actions.handler.ActionHandler;
import org.springframework.stereotype.Component;

/**
 * Handles the ADMIN_OVERRIDE_ORDER_STATUS action to manually trigger order states via the AI platform.
 * 
 * ✓ DECOUPLED: Uses OrderPlugin interface, not specific implementation
 * ✓ CONFIGURABLE: Plugin is selected via OrderPluginManager
 * ✓ TESTABLE: Can be tested with any OrderPlugin implementation
 */
@Component
@AgentIdentifier("commerce.admin-override-order-status-action")
@AgentMetadata(
        name = "Admin Order Override Action Agent",
        version = "1.0.0",
        description = "Allows privileged workflows to override an order's status through the configured order plugin.",
        goal = "Apply an administrative order status override when support or testing requires it."
)
public class AdminOverrideOrderStatusActionHandler implements ActionHandler {

    private final OrderPluginManager orderPluginManager;

    public AdminOverrideOrderStatusActionHandler(OrderPluginManager orderPluginManager) {
        this.orderPluginManager = orderPluginManager;
    }

    @Override
    public boolean supports(ActionType actionType) {
        return ActionType.ADMIN_OVERRIDE_ORDER_STATUS == actionType;
    }

    @Override
    public Object handle(ActionRequest request) {
        // Payload validation service guarantees these exist based on SchemaRegistry
        String orderId = (String) request.getPayload().get("order_id");
        String statusStr = (String) request.getPayload().get("status");
        
        OrderStatus newStatus;
        try {
            newStatus = OrderStatus.valueOf(statusStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new InvalidActionException("Invalid order status override: " + statusStr);
        }

        // Convert OrderStatus enum to string for OrderPlugin via manager
        OrderPlugin plugin = orderPluginManager.getDefaultPlugin();
        plugin.setOverride(orderId, newStatus.name());

        return new OverrideResponseModel(orderId, newStatus, "Order status successfully overridden.");
    }
}
