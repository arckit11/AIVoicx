package com.vnova.core.commerce.action;

import com.vnova.core.commerce.model.OrderStatus;
import com.vnova.core.commerce.model.OverrideResponseModel;
import com.vnova.core.commerce.service.FakeOrderService;
import com.voixnova.core.actions.ActionType;
import com.voixnova.core.actions.dto.ActionRequest;
import com.voixnova.core.actions.exception.InvalidActionException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

class AdminOverrideOrderStatusActionHandlerTest {

    private FakeOrderService service;
    private AdminOverrideOrderStatusActionHandler handler;

    @BeforeEach
    void setUp() {
        service = Mockito.mock(FakeOrderService.class);
        handler = new AdminOverrideOrderStatusActionHandler(service);
    }

    @Test
    void supports_AdminOverrideAction_ReturnsTrue() {
        assertTrue(handler.supports(ActionType.ADMIN_OVERRIDE_ORDER_STATUS));
    }

    @Test
    void handle_ValidRequest_ReturnsResponseAndSetsOverride() {
        ActionRequest request = new ActionRequest();
        request.setAction("ADMIN_OVERRIDE_ORDER_STATUS");
        request.setPayload(Map.of("order_id", "ORD-123", "status", "PAYMENT_FAILED"));

        Object result = handler.handle(request);
        
        verify(service).setOverride(eq("ORD-123"), eq(OrderStatus.PAYMENT_FAILED));
        assertTrue(result instanceof OverrideResponseModel);
        
        OverrideResponseModel response = (OverrideResponseModel) result;
        assertEquals("ORD-123", response.getOrderId());
        assertEquals(OrderStatus.PAYMENT_FAILED, response.getStatus());
    }

    @Test
    void handle_InvalidStatus_ThrowsException() {
        ActionRequest request = new ActionRequest();
        request.setAction("ADMIN_OVERRIDE_ORDER_STATUS");
        request.setPayload(Map.of("order_id", "ORD-123", "status", "NOT_A_REAL_STATUS"));

        assertThrows(InvalidActionException.class, () -> handler.handle(request));
    }
}
