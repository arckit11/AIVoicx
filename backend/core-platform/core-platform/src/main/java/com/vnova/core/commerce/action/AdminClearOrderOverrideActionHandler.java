package com.vnova.core.commerce.action;

import com.vnova.core.commerce.service.FakeOrderService;
import com.voixnova.core.actions.ActionType;
import com.voixnova.core.actions.dto.ActionRequest;
import com.voixnova.core.actions.handler.ActionHandler;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Handles the ADMIN_CLEAR_ORDER_OVERRIDE action to restore deterministic behavior.
 */
@Component
public class AdminClearOrderOverrideActionHandler implements ActionHandler {

    private final FakeOrderService fakeOrderService;

    public AdminClearOrderOverrideActionHandler(FakeOrderService fakeOrderService) {
        this.fakeOrderService = fakeOrderService;
    }

    @Override
    public boolean supports(ActionType actionType) {
        return ActionType.ADMIN_CLEAR_ORDER_OVERRIDE == actionType;
    }

    @Override
    public Object handle(ActionRequest request) {
        String orderId = (String) request.getPayload().get("order_id");
        fakeOrderService.clearOverride(orderId);

        return Map.of(
            "order_id", orderId,
            "message", "Order override cleared. Restored to deterministic state."
        );
    }
}
