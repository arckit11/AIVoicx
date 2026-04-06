package com.vnova.core.commerce.action;

import com.vnova.execution.commerce.fake.FakeOrderPlugin;
import com.vnova.execution.commerce.model.OrderStatusRequest;
import com.vnova.execution.commerce.model.OrderStatusResponse;
import com.voixnova.core.actions.ActionType;
import com.voixnova.core.actions.dto.ActionRequest;
import com.voixnova.core.actions.handler.ActionHandler;
import org.springframework.stereotype.Component;

/**
 * Handles the ORDER_STATUS action by querying the FakeOrderPlugin.
 * 
 * ⚠️ WARNING: This handler couples to FakeOrderPlugin (a specific impl).
 * It exists only for admin/testing purposes.
 * For production drivers, use OrderPlugin interface only.
 */
@Component
public class OrderStatusActionHandler implements ActionHandler {

    private final FakeOrderPlugin fakeOrderPlugin;

    public OrderStatusActionHandler(FakeOrderPlugin fakeOrderPlugin) {
        this.fakeOrderPlugin = fakeOrderPlugin;
    }

    @Override
    public boolean supports(ActionType actionType) {
        return ActionType.ORDER_STATUS == actionType;
    }

    @Override
    public Object handle(ActionRequest request) {
        // The payload validation service ensures "order_id" is present
        String orderId = (String) request.getPayload().get("order_id");
        OrderStatusResponse response = fakeOrderPlugin.getOrderStatus(new OrderStatusRequest(orderId));
        return response;
    }
}
