package com.vnova.core.commerce.action;

import com.vnova.execution.commerce.fake.FakeOrderPlugin;
import com.voixnova.core.actions.ActionType;
import com.voixnova.core.actions.dto.ActionRequest;
import com.voixnova.core.actions.handler.ActionHandler;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Handles the ADMIN_CLEAR_ORDER_OVERRIDE action to restore deterministic behavior.
 * 
 * ⚠️ WARNING: This handler couples to FakeOrderPlugin (a specific impl).
 * It exists only for admin/testing purposes.
 * For production drivers, use OrderPlugin interface only.
 */
@Component
public class AdminClearOrderOverrideActionHandler implements ActionHandler {

    private final FakeOrderPlugin fakeOrderPlugin;

    public AdminClearOrderOverrideActionHandler(FakeOrderPlugin fakeOrderPlugin) {
        this.fakeOrderPlugin = fakeOrderPlugin;
    }

    @Override
    public boolean supports(ActionType actionType) {
        return ActionType.ADMIN_CLEAR_ORDER_OVERRIDE == actionType;
    }

    @Override
    public Object handle(ActionRequest request) {
        String orderId = (String) request.getPayload().get("order_id");
        fakeOrderPlugin.clearOverride(orderId);

        return Map.of(
            "order_id", orderId,
            "message", "Order override cleared. Restored to deterministic state."
        );
    }
}
