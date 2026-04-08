package com.vnova.core.commerce.action;

import com.vnova.core.agent.AgentIdentifier;
import com.vnova.execution.commerce.model.OrderStatusRequest;
import com.vnova.execution.commerce.model.OrderStatusResponse;
import com.vnova.execution.commerce.plugin.OrderPlugin;
import com.vnova.execution.commerce.plugin.OrderPluginManager;
import com.voixnova.core.actions.ActionType;
import com.voixnova.core.actions.dto.ActionRequest;
import com.voixnova.core.actions.handler.ActionHandler;
import org.springframework.stereotype.Component;

/**
 * Handles the ORDER_STATUS action by routing to the configured OrderPlugin.
 * 
 * ✓ DECOUPLED: Uses OrderPlugin interface, not specific implementation
 * ✓ CONFIGURABLE: Plugin is selected via OrderPluginManager 
 * ✓ TESTABLE: Can be tested with any OrderPlugin implementation
 */
@Component
@AgentIdentifier("commerce.order-status-action")
public class OrderStatusActionHandler implements ActionHandler {

    private final OrderPluginManager orderPluginManager;

    public OrderStatusActionHandler(OrderPluginManager orderPluginManager) {
        this.orderPluginManager = orderPluginManager;
    }

    @Override
    public boolean supports(ActionType actionType) {
        return ActionType.ORDER_STATUS == actionType;
    }

    @Override
    public Object handle(ActionRequest request) {
        // The payload validation service ensures "order_id" is present
        String orderId = (String) request.getPayload().get("order_id");
        OrderPlugin plugin = orderPluginManager.getDefaultPlugin();
        OrderStatusResponse response = plugin.getOrderStatus(new OrderStatusRequest(orderId));
        return response;
    }
}
