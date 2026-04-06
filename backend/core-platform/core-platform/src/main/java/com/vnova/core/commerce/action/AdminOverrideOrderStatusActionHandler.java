package com.vnova.core.commerce.action;

import com.vnova.core.commerce.model.OrderStatus;
import com.vnova.core.commerce.model.OverrideResponseModel;
import com.vnova.execution.commerce.fake.FakeOrderPlugin;
import com.voixnova.core.actions.ActionType;
import com.voixnova.core.actions.dto.ActionRequest;
import com.voixnova.core.actions.exception.InvalidActionException;
import com.voixnova.core.actions.handler.ActionHandler;
import org.springframework.stereotype.Component;

/**
 * Handles the ADMIN_OVERRIDE_ORDER_STATUS action to manually trigger order states via the AI platform.
 * 
 * ⚠️ WARNING: This handler couples to FakeOrderPlugin (a specific impl).
 * It exists only for admin/testing purposes.
 * For production drivers, use OrderPlugin interface only.
 */
@Component
public class AdminOverrideOrderStatusActionHandler implements ActionHandler {

    private final FakeOrderPlugin fakeOrderPlugin;

    public AdminOverrideOrderStatusActionHandler(FakeOrderPlugin fakeOrderPlugin) {
        this.fakeOrderPlugin = fakeOrderPlugin;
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

        // Convert OrderStatus enum to string for FakeOrderPlugin
        fakeOrderPlugin.setOverride(orderId, newStatus.name());

        return new OverrideResponseModel(orderId, newStatus, "Order status successfully overridden.");
    }
}
