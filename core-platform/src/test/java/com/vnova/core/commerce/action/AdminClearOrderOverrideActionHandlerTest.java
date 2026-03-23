package com.vnova.core.commerce.action;

import com.vnova.core.commerce.service.FakeOrderService;
import com.voixnova.core.actions.ActionType;
import com.voixnova.core.actions.dto.ActionRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

class AdminClearOrderOverrideActionHandlerTest {

    private FakeOrderService service;
    private AdminClearOrderOverrideActionHandler handler;

    @BeforeEach
    void setUp() {
        service = Mockito.mock(FakeOrderService.class);
        handler = new AdminClearOrderOverrideActionHandler(service);
    }

    @Test
    void supports_AdminClearAction_ReturnsTrue() {
        assertTrue(handler.supports(ActionType.ADMIN_CLEAR_ORDER_OVERRIDE));
    }

    @Test
    void handle_ValidRequest_ClearsOverrideAndReturnsConfirmation() {
        ActionRequest request = new ActionRequest();
        request.setAction("ADMIN_CLEAR_ORDER_OVERRIDE");
        request.setPayload(Map.of("order_id", "ORD-456"));

        Object result = handler.handle(request);
        
        verify(service).clearOverride(eq("ORD-456"));
        assertTrue(result instanceof Map);
        
        @SuppressWarnings("unchecked")
        Map<String, String> responseMap = (Map<String, String>) result;
        assertEquals("ORD-456", responseMap.get("order_id"));
        assertTrue(responseMap.get("message").contains("cleared"));
    }
}
