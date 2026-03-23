package com.vnova.core.commerce.action;

import com.vnova.core.commerce.model.FakeOrderModel;
import com.vnova.core.commerce.model.OrderStatus;
import com.vnova.core.commerce.service.FakeOrderService;
import com.voixnova.core.actions.ActionType;
import com.voixnova.core.actions.dto.ActionRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

class OrderStatusActionHandlerTest {

    private FakeOrderService service;
    private OrderStatusActionHandler handler;

    @BeforeEach
    void setUp() {
        service = Mockito.mock(FakeOrderService.class);
        handler = new OrderStatusActionHandler(service);
    }

    @Test
    void supports_OrderStatusAction_ReturnsTrue() {
        assertTrue(handler.supports(ActionType.ORDER_STATUS));
    }

    @Test
    void handle_ValidRequest_ReturnsFakeOrderModel() {
        ActionRequest request = new ActionRequest();
        request.setAction("ORDER_STATUS");
        request.setPayload(Map.of("order_id", "ORD-123"));

        FakeOrderModel mockModel = new FakeOrderModel("ORD-123", OrderStatus.CREATED, Instant.now(), Instant.now(), Instant.now(), List.of());
        when(service.getOrderStatus("ORD-123")).thenReturn(mockModel);

        Object result = handler.handle(request);
        assertEquals(mockModel, result);
    }
}
