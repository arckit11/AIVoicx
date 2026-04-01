package com.vnova.core.commerce.action;

import com.vnova.core.commerce.service.FakeOrderService;
import com.voixnova.core.actions.ActionType;
import com.voixnova.core.actions.dto.ActionRequest;
import com.voixnova.core.actions.handler.ActionHandler;
import org.springframework.stereotype.Component;

/**
 * Handles the ORDER_STATUS action by querying the FakeOrderService.
 */
@Component
public class OrderStatusActionHandler implements ActionHandler {

    private final FakeOrderService fakeOrderService;

    public OrderStatusActionHandler(FakeOrderService fakeOrderService) {
        this.fakeOrderService = fakeOrderService;
    }

    @Override
    public boolean supports(ActionType actionType) {
        return ActionType.ORDER_STATUS == actionType;
    }

    @Override
    public Object handle(ActionRequest request) {
        // The payload validation service ensures "order_id" is present
        String orderId = (String) request.getPayload().get("order_id");
        return fakeOrderService.getOrderStatus(orderId);
    }
}
